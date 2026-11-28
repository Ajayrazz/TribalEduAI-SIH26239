# Setup — AI service (`apps/ai-service`)
**Stack:** Python 3.11 (Docker), FastAPI, pydantic v2, httpx. OCR (PaddleOCR) is added in Phase 5, and the Gemini adapter in Phase 9.

```bash
make test-ai          # ruff lint + format check + pytest inside the python:3.11 image (the CI gate)
make ai-lock          # re-pin requirements*.txt after editing requirements*.in
```
Local run without Docker (requires a Python 3.11 interpreter):
```bash
cd apps/ai-service && python3.11 -m venv .venv && . .venv/bin/activate
pip install -r requirements-dev.txt && uvicorn app.main:app --reload --port 8000
```
- All configuration is in `app/config.py` (env vars: `AI_SERVICE_TOKEN`, `API_INTERNAL_TOKEN`, `API_CALLBACK_BASE_URL`, `LLM_PROVIDER`,
  `GEMINI_API_KEY`, `GEMINI_MODEL`, timeouts).
- Contracts are in `app/contracts.py`; the published OpenAPI is `docs/api/ai-service.openapi.json`.
- LLM providers live in `app/llm/`. To add one, implement `LlmProvider` and register it in `factory.py`.
- Prompts live in `app/prompts/*.md` and are versioned by hash.
