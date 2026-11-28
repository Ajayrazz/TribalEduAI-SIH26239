# 07 — API specification
Source: R§7. **The machine-readable contracts are authoritative:** [api/openapi.json](api/openapi.json) (core API) and
[api/ai-service.openapi.json](api/ai-service.openapi.json). CI fails on drift (`make contracts`).

## Conventions (R§7.1)
Base path `/api/v1` · JSON UTF-8 · UUID IDs, non-sequential public numbers · ISO-8601 UTC · cursor pagination with a page-size cap ·
`Idempotency-Key` on submit and other retry-prone commands · `If-Match`/`rowVersion` on edits · storage keys and public document URLs are never returned.

## Envelopes (R§7.2), implemented
```json
{ "data": { }, "meta": { "traceId": "…" } }
{ "error": { "code": "VALIDATION_ERROR", "message": "…", "fieldErrors": [{"field":"dob","code":"…","message":"…"}], "traceId": "…" } }
```
Every response carries `X-Trace-Id`; a well-formed incoming `X-Trace-Id` is propagated.
Errors never contain stack traces, SQL, prompts or storage keys.

## Implemented endpoints (Phase 1)
| Method | Path | Auth | Purpose |
|---|---|---|---|
| GET | `/api/v1/system/status` | public | component health (UP/DOWN + latency only) |
| POST | `/api/v1/system/ai-roundtrip` | public + CSRF; **only when `DIAGNOSTICS_ENABLED=true`** | enqueue a PING job |
| GET | `/api/v1/system/ai-roundtrip/{jobId}` | public; diagnostics only | poll a PING job |
| POST | `/internal/ai/jobs/{jobId}/result` | `X-Service-Token` | AI result callback; idempotent on `resultId` |
| GET | `/actuator/health/{liveness,readiness}` | public | container probes |
| — | AI: `POST /v1/jobs` (service token, 202), `GET /health` | | see ai-service contract |

## Planned endpoint catalogue (R§7.3)
auth (register/login/logout, `GET /me`) · schemes and versions · applications (create, patch with rowVersion, submit with Idempotency-Key) ·
documents (upload-session, complete, list) · eligibility (view, evaluate, preview) · deficiencies (raise, respond) · assignments, reviews,
committee-assessments, decisions · timeline · grievances · admin (dashboard, scheme-version validate/publish) · assistant (ask).
Each is added contract-first in the phase listed in MASTER-PLAN §7.

## Security requirements (R§7.7)
Server-side object authorisation · DTO allow-lists (Java records) · validated bodies · rate limits on auth, upload, assistant and catalogue (Phase 2) ·
CSRF with SameSite cookies (✅ SPA CSRF; header `X-XSRF-TOKEN`) · consistent 404/403 · service identity on internal routes (✅ token; mTLS before production).
