import uuid

from tests.conftest import CALLBACK_BASE, TOKEN


def _job(job_type="PING", **overrides):
    job_id = str(uuid.uuid4())
    body = {
        "jobId": job_id,
        "jobType": job_type,
        "payload": {"message": "ping"},
        "callbackUrl": f"{CALLBACK_BASE}/internal/ai/jobs/{job_id}/result",
        "correlationId": "trace-12345678",
    }
    body.update(overrides)
    return body


def test_jobs_require_service_token(client, callbacks):
    assert client.post("/v1/jobs", json=_job()).status_code == 401
    assert client.post("/v1/jobs", json=_job(), headers={"X-Service-Token": "nope"}).status_code == 401
    assert callbacks == []


def test_ping_job_is_accepted_and_result_called_back(client, callbacks):
    body = _job()
    r = client.post("/v1/jobs", json=body, headers={"X-Service-Token": TOKEN})
    assert r.status_code == 202
    assert r.json() == {"jobId": body["jobId"], "accepted": True, "duplicate": False}
    assert len(callbacks) == 1
    _, cb = callbacks[0]
    assert cb.status == "SUCCEEDED"
    assert cb.output["pong"] is True


def test_duplicate_job_is_acknowledged_without_reprocessing(client, callbacks):
    body = _job()
    client.post("/v1/jobs", json=body, headers={"X-Service-Token": TOKEN})
    r = client.post("/v1/jobs", json=body, headers={"X-Service-Token": TOKEN})
    assert r.status_code == 202
    assert r.json()["duplicate"] is True
    assert len(callbacks) == 1


def test_foreign_callback_url_is_rejected(client, callbacks):
    body = _job(callbackUrl="http://attacker.example/steal")
    r = client.post("/v1/jobs", json=body, headers={"X-Service-Token": TOKEN})
    assert r.status_code == 422
    assert callbacks == []


def test_unknown_job_type_is_rejected(client, callbacks):
    r = client.post("/v1/jobs", json=_job(job_type="APPROVE_APPLICATION"), headers={"X-Service-Token": TOKEN})
    assert r.status_code == 422


def test_document_stub_always_routes_to_human_review(client, callbacks):
    body = _job("DOCUMENT_PROCESS", payload={"documentId": str(uuid.uuid4())})
    client.post("/v1/jobs", json=body, headers={"X-Service-Token": TOKEN})
    _, cb = callbacks[0]
    out = cb.output
    assert out["status"] == "REVIEW_REQUIRED"
    assert out["flags"][0]["code"] == "STUB_PIPELINE"
    assert out["documentClass"] == {"value": "UNKNOWN", "confidence": 0.0}
    assert {"pipelineVersion", "modelVersion", "fields"} <= out.keys()
