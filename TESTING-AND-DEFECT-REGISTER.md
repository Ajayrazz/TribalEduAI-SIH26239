# TESTING-AND-DEFECT-REGISTER.md — TribalEduAI

Every result below comes from an actual run. Nothing is estimated or copied from plans.
**Latest run (Phase 3, 2026-11-29, local):** API 58/58 · web 18/18 (+ lint, typecheck, production build) · AI 11/11 (unchanged) · E2E 44 tests: every test passed locally, but not all in one run (see note) · smoke 13/13 · contracts regenerated (32 paths) · ER in sync (15 tables).
**E2E note (Phase 3):** in the latest local run the 12 new scheme tests and 30 others passed; the 2 registration tests were refused with `RATE_LIMITED` because repeated local runs within one hour exceeded the API's per-IP registration limit (10/h). Those 2 passed earlier the same day. A single clean run of all 44 then passed in CI (below).
**Previous run (Phase 2, 2026-11-29, local):** API 37/37 · web 18/18 (+ lint, typecheck) · AI 11/11 (unchanged) · E2E 32/32 (desktop + mobile) · smoke 11/11 · contracts regenerated · ER in sync (12 tables).
**CI evidence (UI-1/UI-2, 2026-11-30):** run [46348095269](https://github.com/Ajayrazz/TribalEduAI-SIH26239/actions/runs/46348095269) on `main` (`HEAD` with DEF-027/028 fixes): web, docs, full stack **44/44 E2E** in one run, secrets scan, all green. The additive catalogue API change was tested in re-run [46347145403](https://github.com/Ajayrazz/TribalEduAI-SIH26239/actions/runs/46347145403): **API 58/58**; that run's stack job failed on the older commit because of DEF-027/DEF-028, fixed in the following commits.
**CI evidence (Phase 3):** GitHub Actions run [46241494326](https://github.com/Ajayrazz/TribalEduAI-SIH26239/actions/runs/46241494326) on PR #17: all jobs green: api 58/58, web 18/18, docs (14/14 Mermaid diagrams rendered, links), full stack (smoke, contracts, ER, **44/44 E2E in one run**), secrets scan; the AI job was skipped (no AI changes).
**CI evidence (Phase 2):** GitHub Actions run [46230145124](https://github.com/Ajayrazz/TribalEduAI-SIH26239/actions/runs/46230145124) on PR #16: all jobs green (api, web, docs, full-stack smoke + contracts + ER + 32 E2E). The previous run (46229863414) failed on one E2E selector (`getByLabel("Role")` also matched "Remove role" buttons): logged as DEF-019, fixed and re-run.
**Runs recorded:** local runs on 2026-11-28 (macOS, Docker Desktop) and GitHub Actions CI run
[46152195579](https://github.com/Ajayrazz/TribalEduAI-SIH26239/actions/runs/46152195579) (push to `main`, commit `9a6038a`): all jobs passed.

## 1. Test summary

| Suite | Tool | Count | Result (2026-11-28) | How to run |
|---|---|---|---|---|
| Backend unit + integration | JUnit 5, Testcontainers (PostgreSQL 17 + pgvector, Redis), ArchUnit | 58 | 58 pass (Phase 3) | `make test-api` |
| AI service | pytest, ruff (Python 3.11 container) | 11 | 11 pass | `make test-ai` |
| Web unit | Vitest, Testing Library, jsdom | 18 | 18 pass (+ lint, typecheck clean) | `make test-web` |
| End-to-end + accessibility | Playwright + axe-core (desktop Chrome, Pixel 7) | 44 (22 × 2 devices) | 44 pass (CI 46241494326) | `make e2e` |
| Smoke (running stack) | bash + curl | 13 checks | 13 pass | `make smoke` |
| Contract drift | OpenAPI diff | 2 documents | no drift | `make contracts` |
| Documentation | Mermaid render (mermaid-cli 11) | 14 diagrams | 14/14 render (after DEF-010 fix) | `make docs-check` |
| Documentation | Relative-link checker | 49 links | 49/49 resolve | `make docs-check` |
| Schema docs | ER generated vs live DB | 15 tables | in sync (Flyway 20261129100000) | `python3 scripts/generate-er.py --check` |
| Deployment config | `docker compose config`, `caddy validate`, `bash -n` | 3 files | valid; only 80/443 published | see docs/deployment |
| CI workflow | actionlint | 1 workflow | 0 errors | `docker run rhysd/actionlint` |

## 2. Test cases

| ID | Module | Scenario | Expected | Actual | Status |
|---|---|---|---|---|---|
| TC-SCH-01 | scheme | Shipped Post-Matric seed passes full submission validation | 0 issues | 0 issues | PASS |
| TC-SCH-02 | scheme | Seed marks exactly PMS-R07 and `top_class_institute_codes` NEEDS_VERIFICATION | 1 rule, 1 param | as expected | PASS |
| TC-SCH-03 | scheme | Unknown operator (`EVAL`), `onUnknown: FAIL`, missing source, bad verification value, bad fact name, undefined param, depth > 8 | each rejected with its JSON path | as expected | PASS |
| TC-SCH-04 | scheme | VERIFIED rule using an unverified param; VERIFIED param without value | rejected | as expected | PASS |
| TC-SCH-05 | scheme | Stage mapped to the wrong role / missing canReject / unknown stage; disallowed MIME type; 50 MB limit | rejected | as expected | PASS |
| TC-SCH-06 | scheme | Draft may be incomplete; submission needs dates, https source, SHA-256, summary, documents, stages, form, rules; academic year 2026-28 rejected | as specified | as expected | PASS |
| TC-SCH-07 | scheme | Availability boundaries in IST (day before open, open day, close day, day after) | UPCOMING, OPEN, OPEN, CLOSED | as expected | PASS |
| TC-SCH-08 | scheme | Canonical JSON hash independent of key order | equal 64-hex hashes | as expected | PASS |
| TC-SCH-09 | scheme | Full lifecycle over HTTP: draft not public; submit (rules hash); author approve → 409 SECOND_PERSON_REQUIRED; approve without acknowledgement → 400; second person approves → PUBLISHED; catalogue lists it; detail shows checksum and NEEDS_VERIFICATION rule; 2 audit events | as specified | as expected | PASS |
| TC-SCH-10 | scheme | Return: author blocked; empty notes → NOTES_REQUIRED; reviewer returns → DRAFT | as specified | as expected | PASS |
| TC-SCH-11 | scheme | Invalid content via PUT → 400 SCHEME_CONTENT_INVALID with JSON-path field errors; stale rowVersion → 409 | as specified | as expected | PASS |
| TC-SCH-12 | scheme | Published row: API edit → 409; direct SQL UPDATE and DELETE refused by trigger; copy → v2; approving v2 retires v1; retire v2 → catalogue 404 | as specified | as expected | PASS |
| TC-SCH-13 | scheme | RBAC: catalogue public; admin API 401 anonymous, 403 applicant, 403 SYSTEM_ADMIN (even with an invalid body, DEF-020); scheme admin 403 on user admin | as specified | as expected | PASS |
| TC-SCH-14 | scheme | Duplicate scheme code → 409; seeding path creates IN_REVIEW, never PUBLISHED | as specified | as expected | PASS |
| E2E-17 | full stack | scheme.admin1 creates + submits a throwaway scheme; own-version warning and SECOND_PERSON_REQUIRED shown in UI; scheme.admin2 approves in UI (acknowledgement enforced); public catalogue search + DEMO tag; detail shows verification badges, source citation and checksum; retire → 404 | as specified | as expected | PASS (2 devices) |
| E2E-18 | full stack | Seeded PMS-ST is IN_REVIEW in admin and absent from the public catalogue | as specified | as expected | PASS (2 devices) |
| E2E-19 | full stack | Return requires notes; returned version shows Draft | as specified | as expected | PASS (2 devices) |
| E2E-20 | full stack | Applicant sees "no permission" on /admin/schemes; API 403 for applicant and SYSTEM_ADMIN | as specified | as expected | PASS (2 devices) |
| E2E-21…22 | a11y | axe WCAG 2.1 AA on /en/schemes, /hi/schemes, scheme detail, admin scheme list, version editor | 0 violations | 0 | PASS (2 devices) |
| SMK-12…13 | full stack | Public catalogue 200; scheme admin API 401 anonymous | as specified | as expected | PASS |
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
| DEF-020 | **Medium (security)** | api | A signed-in user without SCHEME_ADMIN who POSTed an invalid body to an admin scheme route got 400 with field errors instead of 403 | Request-body validation runs before class-level `@PreAuthorize`; the URL rule only required authentication | URL-level `hasRole SCHEME_ADMIN` for scheme admin paths; all other `/api/v1/admin/**` denied (D-055); method security kept | FIXED | PASS (TC-SCH-13) |
| DEF-021 | Medium | api | Approve/return with `{}` failed with MALFORMED_REQUEST | Jackson 3 rejects a missing value for a primitive `boolean` record component | `Boolean`, null treated as false | FIXED | PASS (TC-SCH-09/10) |
| DEF-022 | Low (test) | e2e | Scheme E2E matched elements from the previous page (strict-mode violations) | Client navigation updates the URL before the new page renders, and Next.js 16 keeps recently visited routes in the DOM as hidden `<Activity>` trees | Wait for an editor-only control; count only `:visible` status chips | FIXED | PASS |
| DEF-023 | Low (test) | e2e | Local back-to-back E2E runs failed with RATE_LIMITED | All workers share 127.0.0.1; login limit 30/min and registration 10/h per IP are working as designed | Scheme spec reuses one session per account per worker (cookie swap) instead of signing in repeatedly; limits unchanged. Local re-runs need a pause or a fresh stack | MITIGATED (test design) | PASS |
| DEF-024 | High (build) | web | Docker build of the web image failed after the new navigation: `usePathname()` outside `<Suspense>` on dynamic routes; the stale container kept serving the old UI | Next.js `cacheComponents` treats the pathname as request data on dynamic routes; lint/typecheck do not detect it | Navigation rendered inside Suspense with a same-height fallback; `npm run build` is now part of the UI check routine | FIXED | PASS (build, E2E) |
| DEF-025 | Low (test) | e2e | Registration journey failed once on desktop: after "Sign out" the test opened /en/profile before the logout request finished | Test race | Wait until the "Sign in" link is visible before navigating | FIXED | PASS (2 devices) |
| DEF-026 | Medium (usability) | web | On mobile, the "Open my profile" button in the new student welcome panel could not be tapped (E2E timeout, mobile only) | A decorative watermark icon was absolutely positioned over the button and captured pointer events | `pointer-events-none` on decorative graphics | FIXED | PASS (2 devices) |
| DEF-027 | Low (test) | e2e | CI (mobile) failed on UI-1: `heading "Schemes"` matched both the admin list heading and the new footer column heading | Selector not scoped after the footer was added | Scoped to `main` | FIXED | PASS (CI) |
| DEF-028 | **High (usability)** | web | On mobile, signed-in users could not tap **Sign out** (CI E2E timeout, system-admin flow) | The UI-2 change that keeps the desktop header on one row (`flex-1 min-w-0` on the identity link) also applied on phones, where the logo/title overflowed over the account buttons | One-row layout only from `md` up, with overflow clipped; verified by clicking Sign out at 412 px and 800 px; long headings wrap anywhere | FIXED | PASS |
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
| TD-10 | Scheme sections are edited as JSON in the admin UI (validated server-side with JSON-path issues), not with a structured form/rule builder | Usability for non-technical scheme admins | Structured editors (P2); the API contract stays the same |
| TD-11 | Per-IP login limit (30/min) and registration limit (10/h) may be too strict where many students share one public IP (CSC centres, hostels, college labs behind NAT) | Legitimate users could be throttled during peak application weeks | **Needs a team decision** before pilot: per-IP + per-account limits, CAPTCHA after N failures, or allow-listed institutional IPs |
| TD-07 | Job dispatcher calls the AI service synchronously within the scheduler tick | Throughput under load | Acceptable for the pilot; revisit at load test (Phase 11) |

## 5. UAT

Not started. Role-based UAT scenarios (applicant, each officer level, committee, admin, grievance officer) will be added as features reach IMPLEMENTED.
