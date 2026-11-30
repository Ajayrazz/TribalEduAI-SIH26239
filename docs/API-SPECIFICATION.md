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

## Implemented endpoints (Phase 3, schemes)
Machine-readable list: docs/api/openapi.json (32 paths in total).
| Method | Path | Auth | Purpose |
|---|---|---|---|
| GET | `/api/v1/schemes?year=&category=&availability=&q=` | public | published versions only; availability OPEN/UPCOMING/CLOSED computed in IST; each item carries `criteria` (rule labels + verification) and `benefit` (first configured benefit) for directory cards |
| GET | `/api/v1/schemes/{code}?year=` | public | detail: summary, benefits, rules (with `source` and `verification`), documents, stages, source URI + SHA-256, content hash, other years |
| GET / POST | `/api/v1/admin/schemes` | SCHEME_ADMIN | list schemes with versions; create a scheme (409 SCHEME_CODE_IN_USE) |
| POST | `/api/v1/admin/schemes/{schemeId}/versions` | SCHEME_ADMIN | new DRAFT for an academic year, optionally `copyFromVersionId` |
| GET / PUT | `/api/v1/admin/scheme-versions/{id}` | SCHEME_ADMIN | view (readiness, review trail, unverified counts); replace DRAFT content (`rowVersion`, 409 STALE_UPDATE) |
| POST | `/api/v1/admin/scheme-versions/{id}/validate` | SCHEME_ADMIN | full readiness check, issues with JSON paths |
| POST | `/api/v1/admin/scheme-versions/{id}/submit` | SCHEME_ADMIN | DRAFT → IN_REVIEW (full validation; rules hash recorded) |
| POST | `/api/v1/admin/scheme-versions/{id}/return` | SCHEME_ADMIN, second person | IN_REVIEW → DRAFT; `notes` required |
| POST | `/api/v1/admin/scheme-versions/{id}/approve` | SCHEME_ADMIN, second person | IN_REVIEW → PUBLISHED; `acknowledgeUnverifiedRules` required if any NEEDS_VERIFICATION item; retires the previous version for that year |
| POST | `/api/v1/admin/scheme-versions/{id}/retire` | SCHEME_ADMIN | PUBLISHED → RETIRED (never deleted) |

Scheme error codes: `SCHEME_CONTENT_INVALID` (400, `fieldErrors[].field` is a JSON path such as `rules.rules[2].source`), `SECOND_PERSON_REQUIRED` (409),
`UNVERIFIED_RULES_NOT_ACKNOWLEDGED` (400), `NOTES_REQUIRED` (400), `INVALID_STATUS` (409), `SCHEME_CODE_IN_USE` (409), `NOT_FOUND` (404).
All `/api/v1/admin/**` paths other than users (SYSTEM_ADMIN) and schemes (SCHEME_ADMIN) are denied by default (D-055).

## Implemented endpoints (Phase 2, identity and profile)
Machine-readable list: docs/api/openapi.json. Summary:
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
