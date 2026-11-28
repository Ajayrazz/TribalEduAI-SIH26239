"""TribalEduAI AI service: document intelligence and the RAG assistant (R§5).

AI here is assistive only. Outputs are machine evidence for human review and can never
approve, reject, rank or authenticate an applicant (R§1.1, R§5.1).
"""

import logging

from fastapi import FastAPI

from app import jobs
from app.config import PIPELINE_VERSION, SERVICE_NAME, get_settings
from app.llm.factory import build_provider

settings = get_settings()
logging.basicConfig(
    level=settings.log_level,
    format="%(asctime)s %(levelname)s %(name)s %(message)s",
)

app = FastAPI(
    title="TribalEduAI AI Service",
    version="0.1.0",
    description="Internal service. Contract: docs/api/ai-service.openapi.yaml",
)
app.include_router(jobs.router)
llm_provider = build_provider(settings)


@app.get("/health", tags=["health"])
def health() -> dict[str, str]:
    return {
        "status": "UP",
        "service": SERVICE_NAME,
        "pipelineVersion": PIPELINE_VERSION,
        "llmProvider": llm_provider.name,
    }
