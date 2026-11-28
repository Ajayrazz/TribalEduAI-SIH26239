"""Asynchronous job intake (POST /v1/jobs -> 202) and result callback to the core API (D-013r, D-024)."""

import asyncio
import logging
import uuid
from collections import OrderedDict
from typing import Any

import httpx
from fastapi import APIRouter, BackgroundTasks, Depends, HTTPException, status

from app.config import PIPELINE_VERSION, SERVICE_NAME, Settings, get_settings
from app.contracts import (
    ClassifiedValue,
    DocumentResult,
    Flag,
    JobAccepted,
    JobRequest,
    JobResultCallback,
)
from app.security import require_service_token

log = logging.getLogger("tribaleduai.ai.jobs")
router = APIRouter(prefix="/v1", dependencies=[Depends(require_service_token)])


class _SeenJobs:
    """Bounded in-memory idempotency guard. The API is the durable source of truth and is itself
    idempotent on resultId; a persistent store is added with the real pipeline (Phase 5)."""

    def __init__(self, capacity: int = 10_000) -> None:
        self._ids: OrderedDict[uuid.UUID, None] = OrderedDict()
        self._capacity = capacity

    def add(self, job_id: uuid.UUID) -> bool:
        if job_id in self._ids:
            return False
        self._ids[job_id] = None
        if len(self._ids) > self._capacity:
            self._ids.popitem(last=False)
        return True

    def clear(self) -> None:
        self._ids.clear()


seen_jobs = _SeenJobs()


def _validate_callback(url: str, settings: Settings, job_id: uuid.UUID) -> None:
    expected = f"{settings.api_callback_base_url.rstrip('/')}/internal/ai/jobs/{job_id}/result"
    if url != expected:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_CONTENT,
            detail={"code": "INVALID_CALLBACK_URL", "message": "Callback URL is not the configured API endpoint."},
        )


@router.post("/jobs", status_code=status.HTTP_202_ACCEPTED, response_model=JobAccepted, response_model_by_alias=True)
async def submit_job(
    request: JobRequest, background: BackgroundTasks, settings: Settings = Depends(get_settings)
) -> JobAccepted:
    _validate_callback(request.callback_url, settings, request.job_id)
    if not seen_jobs.add(request.job_id):
        return JobAccepted(job_id=request.job_id, duplicate=True)
    background.add_task(process_job, request, settings)
    return JobAccepted(job_id=request.job_id)


def run_job(request: JobRequest) -> dict[str, Any]:
    """Executes a job and returns its output. Phase 1: PING and a stub document pipeline."""
    if request.job_type == "PING":
        return {
            "pong": True,
            "echo": str(request.payload.get("message", ""))[:100],
            "service": SERVICE_NAME,
            "pipelineVersion": PIPELINE_VERSION,
        }
    if request.job_type == "DOCUMENT_PROCESS":
        # Stub until Phase 5 (PaddleOCR). Always routes to human review; never a decision.
        doc_id = request.payload.get("documentId")
        result = DocumentResult(
            job_id=request.job_id,
            document_id=uuid.UUID(doc_id) if doc_id else None,
            pipeline_version=PIPELINE_VERSION,
            model_version="stub@0",
            document_class=ClassifiedValue(value="UNKNOWN", confidence=0.0),
            flags=[
                Flag(
                    code="STUB_PIPELINE",
                    severity="REVIEW",
                    message="Automatic extraction is not enabled yet; manual review required.",
                )
            ],
            status="REVIEW_REQUIRED",
        )
        return result.model_dump(by_alias=True, mode="json")
    raise ValueError(f"Unsupported job type {request.job_type}")


async def process_job(request: JobRequest, settings: Settings) -> None:
    try:
        callback = JobResultCallback(result_id=str(uuid.uuid4()), status="SUCCEEDED", output=run_job(request))
    except Exception as exc:  # report failure to the API instead of dropping the job
        log.exception("job %s failed", request.job_id)
        callback = JobResultCallback(
            result_id=str(uuid.uuid4()), status="FAILED", error=f"{type(exc).__name__}: processing failed"
        )
    await send_callback(request, callback, settings)


async def send_callback(request: JobRequest, callback: JobResultCallback, settings: Settings) -> bool:
    headers = {
        "X-Service-Token": settings.api_internal_token.get_secret_value(),
        "X-Trace-Id": request.correlation_id,
    }
    body = callback.model_dump(by_alias=True, mode="json", exclude_none=True)
    async with httpx.AsyncClient(timeout=settings.callback_timeout_seconds) as client:
        for attempt in range(1, settings.callback_max_attempts + 1):
            try:
                resp = await client.post(request.callback_url, json=body, headers=headers)
                if resp.status_code < 500:
                    if resp.status_code >= 400:
                        log.warning("callback for job %s rejected: HTTP %s", request.job_id, resp.status_code)
                    return resp.is_success
            except httpx.HTTPError as exc:
                log.warning("callback attempt %s for job %s failed: %s", attempt, request.job_id, type(exc).__name__)
            await asyncio.sleep(min(2**attempt, 10))
    # The API re-queues jobs whose result never arrives (dispatch timeout), so nothing is lost.
    log.error("giving up on callback for job %s", request.job_id)
    return False
