import pytest
from fastapi.testclient import TestClient

from app import jobs
from app.main import app

TOKEN = "local_dev_ai_token_change_me"
CALLBACK_BASE = "http://localhost:8080"


@pytest.fixture
def client():
    jobs.seen_jobs.clear()
    with TestClient(app) as c:
        yield c


@pytest.fixture
def callbacks(monkeypatch):
    """Captures result callbacks instead of calling the real API."""
    sent = []

    async def fake_send(request, callback, settings):
        sent.append((request, callback))
        return True

    monkeypatch.setattr(jobs, "send_callback", fake_send)
    return sent
