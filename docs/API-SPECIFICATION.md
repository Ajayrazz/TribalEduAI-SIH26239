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

## Implemented endpoints (Phase 2, identity and profile)
Machine-readable list: docs/api/openapi.json (22 paths). Summary:
| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | `/api/v1/auth/register` | public + CSRF | applicant registration; always 202 (no enumeration); OTP emailed |
| POST | `/api/v1/auth/verify-email` | public + CSRF | 6-digit code → account ACTIVE |
| POST | `/api/v1/auth/resend-verification` | public + CSRF | 202; cooldown 60 s, max 5/h |
| POST | `/api/v1/auth/login` | public + CSRF | server session cookie `TEA_SESSION` (HttpOnly, SameSite=Lax); returns `/me` view |
| POST | `/api/v1/auth/logout` | session + CSRF | 204; Spring Security filter endpoint (**not in generated OpenAPI**, TD-09) |
| POST | `/api/v1/auth/password-reset/request` · `/confirm` | public + CSRF | reset or officer set-up; confirm revokes all sessions |
| GET / PATCH | `/api/v1/me` | session | current user, scoped roles with scope names; language preference |
| GET / PUT | `/api/v1/me/profile` · GET `/history` | APPLICANT | own profile only (no id in URL); PUT needs `rowVersion` (409 STALE_UPDATE) |
| GET | `/api/v1/reference/states`, `/states/{id}/districts`, `/districts/{id}/institutions`, `/institutions/{id}` | public | reference data (no personal data) |
| GET / POST | `/api/v1/admin/users` | SYSTEM_ADMIN | search; create officer (set-up code emailed) |
| POST / DELETE | `/api/v1/admin/users/{id}/roles` · `/roles/{grantId}` | SYSTEM_ADMIN | grant/revoke scoped role (sessions revoked) |
| POST | `/api/v1/admin/users/{id}/disable` · `/enable` | SYSTEM_ADMIN | disable revokes sessions; no self-administration |

Error codes clients should handle: `VALIDATION_ERROR` (with fieldErrors), `INVALID_CREDENTIALS`, `EMAIL_NOT_VERIFIED`, `ACCOUNT_TEMPORARILY_LOCKED`, `ACCOUNT_DISABLED`,
`INVALID_OR_EXPIRED_CODE`, `RATE_LIMITED` (429), `STALE_UPDATE` (409), `SEPARATION_OF_DUTIES` (409), `INVALID_SCOPE_FOR_ROLE`, `UNKNOWN_SCOPE`, `SELF_ADMINISTRATION`, `FORBIDDEN`, `UNAUTHENTICATED`.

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
