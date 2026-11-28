# TESTING-AND-DEFECT-REGISTER.md — TribalEduAI

Every result below comes from an actual run. Nothing is estimated or copied from plans.
**Runs recorded:** local runs on 2026-11-28 (macOS, Docker Desktop) and GitHub Actions CI run
[46152195579](https://github.com/Ajayrazz/TribalEduAI-SIH26239/actions/runs/46152195579) (push to `main`, commit `9a6038a`): all jobs passed.

## 1. Test summary

| Suite | Tool | Count | Result (2026-11-28) | How to run |
|---|---|---|---|---|
| Backend unit + integration | JUnit 5, Testcontainers (PostgreSQL 17 + pgvector, Redis), ArchUnit | 14 | 14 pass | `make test-api` |
| AI service | pytest, ruff (Python 3.11 container) | 11 | 11 pass | `make test-ai` |
| Web unit | Vitest, Testing Library, jsdom | 13 | 13 pass (+ lint, typecheck clean) | `make test-web` |
| End-to-end + accessibility | Playwright + axe-core (desktop Chrome, Pixel 7) | 14 (7 × 2 devices) | 14 pass | `make e2e` |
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
| DEF-009 | Medium | CI | Dependabot opened PRs that bump runtimes against decisions (Python 3.15, Java 24, Node 26, TS 7) | No ignore rules in the Dependabot config | PR #14 adds ignore rules and grouping | FIX IN REVIEW (PR #14 open) | pending merge |

## 4. Known technical debt (not defects, tracked for later phases)

| ID | Item | Risk | Planned resolution |
|---|---|---|---|
| TD-01 | Diagnostics endpoint (`POST /api/v1/system/ai-roundtrip`) is public and enabled by default | Abuse if deployed with the default setting | Default to `false` outside `local`; rate limit (Phase 2) |
| TD-02 | AI service job-ID dedupe is in memory | Lost on restart (API dedupe still protects correctness) | Persistent store in Phase 5 (D-036) |
| TD-03 | GitHub Actions pinned by major tag, not SHA; `dorny/paths-filter@v3` runs on deprecated Node 20 | Supply chain / future breakage | Merge grouped action updates; SHA-pin in Phase 11 |
| TD-04 | `node:24-alpine` not pinned to a patch version | Non-reproducible web image | Pin a patch tag |
| TD-05 | Starlette deprecation warning for the httpx-based TestClient | Future test breakage | Follow the upstream migration when stable |
| TD-06 | No Content-Security-Policy on web yet | XSS hardening | With the authenticated UI (Phase 2) |
| TD-07 | Job dispatcher calls the AI service synchronously within the scheduler tick | Throughput under load | Acceptable for the pilot; revisit at load test (Phase 11) |

## 5. UAT

Not started. Role-based UAT scenarios (applicant, each officer level, committee, admin, grievance officer) will be added as features reach IMPLEMENTED.
