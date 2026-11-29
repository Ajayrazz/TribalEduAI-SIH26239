# TESTING-AND-DEFECT-REGISTER.md — TribalEduAI

Every result below comes from an actual run. Nothing is estimated or copied from plans.
**Latest run (Phase 2, 2026-11-29, local):** API 37/37 · web 18/18 (+ lint, typecheck) · AI 11/11 (unchanged) · E2E 32/32 (desktop + mobile) · smoke 11/11 · contracts regenerated · ER in sync (12 tables).
**CI evidence (Phase 2):** GitHub Actions run [46230145124](https://github.com/Ajayrazz/TribalEduAI-SIH26239/actions/runs/46230145124) on PR #16: all jobs green (api, web, docs, full-stack smoke + contracts + ER + 32 E2E). The previous run (46229863414) failed on one E2E selector (`getByLabel("Role")` also matched "Remove role" buttons): logged as DEF-019, fixed and re-run.
**Runs recorded:** local runs on 2026-11-28 (macOS, Docker Desktop) and GitHub Actions CI run
[46152195579](https://github.com/Ajayrazz/TribalEduAI-SIH26239/actions/runs/46152195579) (push to `main`, commit `9a6038a`): all jobs passed.

## 1. Test summary

| Suite | Tool | Count | Result (2026-11-28) | How to run |
|---|---|---|---|---|
| Backend unit + integration | JUnit 5, Testcontainers (PostgreSQL 17 + pgvector, Redis), ArchUnit | 37 | 37 pass (Phase 2) | `make test-api` |
| AI service | pytest, ruff (Python 3.11 container) | 11 | 11 pass | `make test-ai` |
| Web unit | Vitest, Testing Library, jsdom | 18 | 18 pass (+ lint, typecheck clean) | `make test-web` |
| End-to-end + accessibility | Playwright + axe-core (desktop Chrome, Pixel 7) | 32 (16 × 2 devices) | 32 pass | `make e2e` |
| Smoke (running stack) | bash + curl | 11 checks | 11 pass | `make smoke` |
| Contract drift | OpenAPI diff | 2 documents | no drift | `make contracts` |
| Documentation | Mermaid render (mermaid-cli 11) | 14 diagrams | 14/14 render (after DEF-010 fix) | `make docs-check` |
| Documentation | Relative-link checker | 49 links | 49/49 resolve | `make docs-check` |
| Schema docs | ER generated vs live DB | 3 tables | in sync (Flyway 20261128120000) | `python3 scripts/generate-er.py --check` |
| Deployment config | `docker compose config`, `caddy validate`, `bash -n` | 3 files | valid; only 80/443 published | see docs/deployment |
| CI workflow | actionlint | 1 workflow | 0 errors | `docker run rhysd/actionlint` |

## 2. Test cases

| ID | Module | Scenario | Expected | Actual | Status |
|---|---|---|---|---|---|
| TC-API-001 | system | GET /api/v1/system/status | 200, envelope with traceId; DB/Redis UP; unreachable AI reported DOWN; overall DEGRADED | as expected | PASS |
| TC-API-002 | shared.web | Well-formed `X-Trace-Id` propagated; malformed one replaced | header echoed / new UUID | as expected | PASS |
| TC-API-003 | security | Protected route without login | 401 `UNAUTHENTICATED` envelope | as expected | PASS |
| TC-API-004 | security | POST without CSRF token, then with it | 403, then 202 | as expected | PASS |
| TC-API-005 | security | /internal callback with no token, a wrong token, then a valid token on an unknown job | 401, 401, 404 | as expected | PASS |
| TC-API-006 | audit | UPDATE/DELETE on audit_events; verify chain | rejected "append-only"; chain intact | as expected | PASS |
| TC-API-007 | shared.web | Unknown route | 404 envelope, no stack trace | as expected | PASS |
| TC-API-008 | audit | Hash is deterministic and changes with every field | — | as expected | PASS |
| TC-API-009…010 | architecture | Module `internal` packages private; shared kernel independent | no violations | as expected | PASS |
| TC-API-011 | architecture | No dependency cycles between modules | none | none | PASS |
| TC-API-012 | jobs | Callback completes job; duplicate result ignored; conflicting result → 409; audited once | as described | as expected | PASS |
| TC-API-013 | jobs | Dispatch failure retried with backoff, then dead-lettered | PENDING (attempt 1) → DEAD | as expected | PASS |
| TC-API-014 | jobs | Stale DISPATCHED job re-queued | PENDING | as expected | PASS |
| TC-AI-01 | ai health | GET /health | UP, provider retrieval_only | as expected | PASS |
| TC-AI-02 | ai jobs | Job without or with a wrong service token | 401, no processing | as expected | PASS |
| TC-AI-03 | ai jobs | PING job | 202 + SUCCEEDED callback | as expected | PASS |
| TC-AI-04 | ai jobs | Duplicate job ID | 202 duplicate=true, processed once | as expected | PASS |
| TC-AI-05 | ai security | Foreign callback URL (SSRF attempt) | 422, no callback | as expected | PASS |
| TC-AI-06 | ai jobs | Unknown job type (e.g. "APPROVE_APPLICATION") | 422 | as expected | PASS |
| TC-AI-07 | ai documents | Stub document job | REVIEW_REQUIRED + STUB_PIPELINE flag, R§5.5 shape | as expected | PASS |
| TC-AI-08 | ai llm | No evidence | abstains, no citations | as expected | PASS |
| TC-AI-09 | ai llm | Passages in Hindi locale | cited passages, Hindi intro | as expected | PASS |
| TC-AI-10 | ai llm | LLM_PROVIDER=gemini before the adapter exists | safe fallback to retrieval_only | as expected | PASS |
| TC-AI-11 | ai prompts | System prompt forbids decisions; versioned | text + 12-char hash | as expected | PASS |
| TC-WEB-01…02 | i18n | en/hi dictionaries have identical keys; no empty strings | equal | as expected | PASS |
| TC-WEB-03…08 | i18n | Accept-Language negotiation (6 cases) | en/hi as specified | as expected | PASS |
| TC-WEB-09…11 | api client | CSRF cookie parsing; envelope unwrap + CSRF header; error mapping | as specified | as expected | PASS |
| TC-WEB-12…13 | ui | Status chip shows text (not colour only); unknown status gets a neutral tone | as specified | as expected | PASS |
| TC-AUTH-01 | identity | Register → login before verify → verify → reuse code → login → /me → logout → /me | 202 → 403 EMAIL_NOT_VERIFIED → 200 → 400 → 200 + cookie HttpOnly/SameSite=Lax → 200 → 204 → 401 | as expected | PASS |
| TC-AUTH-02 | identity | OTP stored only as HMAC | 64-hex hash, code absent | as expected | PASS |
| TC-AUTH-03 | identity | 5 wrong codes, then correct; expired code | all rejected | as expected | PASS |
| TC-AUTH-04 | identity | Resend within cooldown | 202, no new email | as expected | PASS |
| TC-AUTH-05 | identity | Register an existing email | 202 + "account exists" email | as expected | PASS |
| TC-AUTH-06 | identity | Weak password | 400 field `password` | as expected | PASS |
| TC-AUTH-07 | identity | Unknown email vs wrong password | identical 401 INVALID_CREDENTIALS | as expected | PASS |
| TC-AUTH-08 | identity | 5 failures, then correct password | 429 ACCOUNT_TEMPORARILY_LOCKED; ACCOUNT_LOCKED audited once | as expected | PASS |
| TC-AUTH-09 | identity | Password reset (unknown email gives the same response) | old session 401; old password 401; new password works | as expected | PASS |
| TC-AUTH-10 | identity | Login without CSRF | 403 | as expected | PASS |
| TC-AUTH-11 | identity | 4th registration of one email within an hour | 429 RATE_LIMITED | as expected | PASS |
| TC-RBAC-01 | identity | Anonymous /me; applicant → /admin | 401; 403 + ACCESS_DENIED audited | as expected | PASS |
| TC-RBAC-02 | identity | Admin creates INSTITUTION-scoped officer → set-up code → login | 201 PENDING; ACCOUNT_SETUP email; officer roles show the scope | as expected | PASS |
| TC-RBAC-03 | identity | Bad scope for role, unknown scope, admin-created applicant, separation-of-duties conflicts | 400 / 400 / 400 / 409 | as expected | PASS |
| TC-RBAC-04 | identity | Admin disables self | 403 SELF_ADMINISTRATION | as expected | PASS |
| TC-RBAC-05 | identity | Disable user | sessions revoked; login 403 ACCOUNT_DISABLED | as expected | PASS |
| TC-RBAC-06 | identity | Role grant | target's sessions revoked | as expected | PASS |
| TC-RBAC-07 | identity | Jurisdiction: institution/district/state coverage | correct true/false | as expected | PASS |
| TC-RBAC-08 | identity | Separation-of-duties matrix (unit) | as specified | as expected | PASS |
| TC-PROF-01 | applicant | Empty profile → full update | 0% → 100%; DOB round-trips; masked bank XXXXXXXX4321; DOB ciphertext in DB; income stored in paise; history of 21 fields | as expected | PASS |
| TC-PROF-02 | applicant | Stale rowVersion | 409 STALE_UPDATE | as expected | PASS |
| TC-PROF-03 | applicant | District not in state; bad IFSC; 12-digit "last4" | 400 with the matching field | as expected | PASS |
| TC-PROF-04 | applicant | Applicant B cannot see A's data; officer has no profile | empty for B; 403 for officer | as expected | PASS |
| TC-WEB-14…17 | web | API error codes localised EN/HI; fallbacks; code-key parity; field-error mapping | as specified | as expected | PASS |
| TC-WEB-18 | web | FormField: exact accessible name, aria-required, aria-describedby | as specified | as expected | PASS |
| E2E-08 | full stack | Register in UI → OTP read from Mailpit → verify → login → fill profile → save → history → sign out → guarded route redirects | completes | as expected | PASS (2 devices) |
| E2E-09 | full stack | Hindi login with unknown email | localised non-revealing error | as expected | PASS (2 devices) |
| E2E-10 | full stack | DEMO sysadmin creates a scoped officer in UI (set-up email arrives); DEMO applicant blocked from admin in UI and API (403) | as specified | as expected | PASS (2 devices) |
| E2E-11…15 | a11y | axe WCAG 2.1 AA on /en/login, /en/register, /hi/register, /en/forgot-password, signed-in profile and admin | 0 violations (after DEF-014 fix) | 0 | PASS (2 devices) |
| E2E-16 | web | Language switch keeps page and query | /hi/login?email=… prefilled | as expected | PASS (2 devices) |
| E2E-01 | web | `/` redirects to a locale; DEMO notice shown | /en or /hi | as expected | PASS (2 devices) |
| E2E-02 | web i18n | Switch to Hindi | URL /hi, `lang="hi"`, Hindi heading | as expected | PASS (2 devices) |
| E2E-03 | full stack | Status page: all 4 components Working; round trip completes | SUCCEEDED, `"pong": true` | as expected | PASS (2 devices) |
| E2E-04 | a11y | First Tab focuses the skip link | focused | as expected | PASS (2 devices) |
| E2E-05…07 | a11y | axe WCAG 2.1 A/AA on /en, /hi, /en/system | 0 violations | 0 violations | PASS (2 devices) |
| SMK-01…11 | full stack | locale redirect, DEMO banner, 4 components UP, overall UP, CSRF cookie, POST without CSRF → 403, round trip SUCCEEDED, protected route 401 | all pass | all pass | PASS |

## 3. Defect register

These defects were found during Phase 1 development and are recorded honestly.

| ID | Severity | Module | Description | Root cause | Fix | Status | Retest |
|---|---|---|---|---|---|---|---|
| DEF-001 | Low | api test | Append-only audit test failed intermittently | Row-level triggers don't fire on an empty table, so the outcome depended on test order | Test inserts its own row first | FIXED | PASS |
| DEF-002 | High (build) | api | Maven could not resolve the parent POM | Project generator wrote `4.2.0.RELEASE`; the Maven artifact version is `4.2.0` | Corrected version | FIXED | PASS |
| DEF-003 | Medium | web | Lint error: `setState` called synchronously inside an effect (cascading renders) | Loader set loading state before awaiting | Rewritten as a promise chain | FIXED | PASS (lint) |
| DEF-004 | High (ops) | infra | `make up` failed: ports 9000 and 5432 already in use on the dev machine | Fixed host ports clashed with other software | All host ports configurable in `.env`; non-default defaults (D-034) | FIXED | PASS (smoke) |
| DEF-005 | High (ops) | infra | Pinned Temurin image had no arm64 build (Apple Silicon) | Newest patch tag not yet multi-arch | Pinned 21.0.11_10 (multi-arch) | FIXED | PASS |
| DEF-006 | Medium | repo | Nested `.git` inside apps/web | create-next-app initialised git despite flags | Removed nested repo | FIXED | verified |
| DEF-007 | Low | ai-service | CI format check failed | Formatter style differed on one file | `ruff format` applied | FIXED | PASS |
| DEF-008 | Low (tooling) | web | npm peer conflict when installing `@vitejs/plugin-react` | Babel 7 (shadcn CLI) vs Babel 8 optional peer | Plugin not needed with Vite 8 (D-035) | WORKED AROUND | PASS |
| DEF-010 | Low | docs | 2 sequence diagrams failed to render | `;` inside a Mermaid message ends the statement | Rephrased the messages; added the render check to CI so it can't regress | FIXED | PASS (14/14) |
| DEF-011 | Low (tooling) | research | Fetch tool rejected tribal.nic.in ("unable to get local issuer certificate") | The fetch tool's CA store lacks the site's chain | Downloaded with curl using the OS trust store; TLS verified, no checks disabled | WORKED AROUND | n/a |
| DEF-012 | **High (security)** | api | Session cookie was `SESSION` **without HttpOnly or SameSite** | Boot 4 does not apply `server.servlet.session.cookie.*` to the Spring Session cookie | Explicit `CookieSerializer` (D-037); test asserts the Set-Cookie flags | FIXED | PASS |
| DEF-013 | High | api | App failed to start: no `FindByIndexNameSessionRepository`; the Phase 1 namespace setting was silently ignored | Boot 4 moved the keys to `spring.session.data.redis.*` | Correct keys (D-038) | FIXED | PASS |
| DEF-014 | Medium (a11y) | web | 19 colour-contrast failures (4.0:1) on "Disable" buttons | shadcn destructive token on a 10% tint | Darker token, computed to ≥ 5.1:1 in all states (D-048) | FIXED | PASS (axe 0) |
| DEF-015 | Medium (a11y) | web | Required-field "*" sat inside `<label>`; required state not exposed to assistive technology | Label markup | Asterisk outside the label; `aria-required` on controls; unit test | FIXED | PASS |
| DEF-016 | Low | infra | `.env` not shell-sourceable (unquoted value with spaces and `<>`) | `.env.example` value | Quoted | FIXED | PASS |
| DEF-017 | Low (UX) | web | Language switch always went to the home page, losing form progress | Static links | Path- and query-preserving switcher; E2E-16 | FIXED | PASS |
| DEF-018 | Medium (security hygiene) | api | Boot created an unused in-memory user with a generated password | UserDetailsServiceAutoConfiguration | Excluded (D-047) | FIXED | verified in logs |
| DEF-019 | Low (test) | e2e | Admin E2E failed in CI only: non-exact label selector matched 13 "Remove role" buttons | Test selector | Exact selectors | FIXED | PASS (CI 46230145124) |
| DEF-009 | Medium | CI | Dependabot opened PRs that bump runtimes against decisions (Python 3.15, Java 24, Node 26, TS 7) | No ignore rules in the Dependabot config | PR #14 adds ignore rules and grouping | FIX IN REVIEW (PR #14 open) | pending merge |

## 4. Known technical debt (not defects, tracked for later phases)

| ID | Item | Risk | Planned resolution |
|---|---|---|---|
| TD-01 | ~~Diagnostics endpoint public and enabled by default~~ | — | **RESOLVED (Phase 2):** default `false`; 10/min per IP rate limit; disabled in the prod overlay |
| TD-02 | AI service job-ID dedupe is in memory | Lost on restart (API dedupe still protects correctness) | Persistent store in Phase 5 (D-036) |
| TD-03 | GitHub Actions pinned by major tag, not SHA; `dorny/paths-filter@v3` runs on deprecated Node 20 | Supply chain / future breakage | Merge grouped action updates; SHA-pin in Phase 11 |
| TD-04 | `node:24-alpine` not pinned to a patch version | Non-reproducible web image | Pin a patch tag |
| TD-05 | Starlette deprecation warning for the httpx-based TestClient | Future test breakage | Follow the upstream migration when stable |
| TD-06 | No Content-Security-Policy on web yet | XSS hardening | With the authenticated UI (Phase 2) |
| TD-08 | Client-side format messages on the profile form, and server field-error texts, are English-only (error **codes** are localised) | Hindi users see some English field hints | Move format messages into the dictionaries (Phase 4 forms work) |
| TD-09 | `POST /api/v1/auth/logout` is a Spring Security filter endpoint, so it is absent from the generated OpenAPI | Contract incompleteness | Documented manually in docs/API-SPECIFICATION.md |
| TD-07 | Job dispatcher calls the AI service synchronously within the scheduler tick | Throughput under load | Acceptable for the pilot; revisit at load test (Phase 11) |

## 5. UAT

Not started. Role-based UAT scenarios (applicant, each officer level, committee, admin, grievance officer) will be added as features reach IMPLEMENTED.
