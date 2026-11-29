# Changelog

All notable changes are documented here. Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased] — Phase 3: scheme catalogue and versioned configuration (branch feat/phase3-schemes)
### Added
- **API:** `schemes`, `scheme_versions`, `scheme_version_reviews` (Flyway); lifecycle DRAFT → IN_REVIEW → PUBLISHED → RETIRED with dual approval,
  acknowledgement of NEEDS_VERIFICATION items, retire-previous on approval, rules hash and content hash; DB trigger making published versions immutable;
  rule DSL v1.0 validator (allow-listed operators, typed operands, size/depth limits, source + verification on every rule and parameter);
  public catalogue `GET /api/v1/schemes[/{code}]`; SCHEME_ADMIN API under `/api/v1/admin/schemes` and `/api/v1/admin/scheme-versions`; audit events.
- **DEMO data:** Post-Matric Scholarship (ST) 2026-27 configuration transcribed from SRC-001 (9 rules, 7 documents, 3 stages, benefits), submitted for review only.
- **Web:** public `/schemes` catalogue and `/schemes/[code]` detail (verification badges, source citations, checksum); admin `/admin/schemes` and version editor; EN/HI strings.
- **Tests:** validator and availability unit tests, scheme lifecycle integration tests, schemes E2E (UI dual approval, catalogue, axe); smoke checks for the catalogue.
### Fixed
- DEF-020 (unauthorised callers saw validation errors before 403 on admin scheme routes), DEF-021 (approve/return failed when the optional acknowledgement flag was omitted).

## [Unreleased] — Phase 2: identity, access control, applicant profile (branch feat/phase2-identity)
### Added
- **API:** registration with email OTP (hashed, expiring, attempt-limited, single-use, rate-limited); Argon2id login with lockout and no user enumeration;
  password reset that revokes all sessions; Redis-indexed server sessions (`TEA_SESSION`, HttpOnly, SameSite=Lax, Secure in production); 12 roles with
  scope (state/district/institution) and separation of duties; SYSTEM_ADMIN user administration (create officer + set-up code, grant/revoke, disable/enable,
  sessions revoked on change); `/me`; applicant profile `/me/profile` (AES-GCM encrypted DOB, IFSC + last 4 only, Aadhaar declaration only, completeness,
  field-level history, optimistic locking); reference data API; localised EN/HI emails; SMS interface with DEMO stub; audit of all auth and admin events;
  first-admin bootstrap; DEMO seeding (13 role accounts on `.test`, fictional institutions); `JurisdictionPolicy` for later work queues.
- **Web:** register, verify email, login, forgot/reset password, account dashboard, profile (cascading selects, completeness meter, history), admin users;
  session provider and route guard; localised error codes; accessible `FormField` (aria-required, aria-describedby); path-preserving language switch.
- **Infra:** `scripts/make-env.sh` (generates PII/HMAC keys and the DEMO password; `--add-missing`); Mailpit wired as SMTP; prod overlay sets Secure cookies and disables API docs.
### Fixed
- DEF-012…018 (see TESTING-AND-DEFECT-REGISTER.md), including the Spring Session cookie missing HttpOnly/SameSite under Boot 4, and colour contrast of destructive buttons.
### Security
- Diagnostics endpoint off by default and rate-limited (TD-01 resolved); Spring Boot's default in-memory user removed.

## [Unreleased] — documentation and research (branch docs/capstone-research-srs-diagrams)
### Added
- Capstone tracking system: tracker with traceability matrix, mentor report, weekly log, technical decisions, test and defect register, deliverables checklist.
- Policy research: source register with 8 official MoTA PDFs (SHA-256); extracted rules for Post-Matric (ST) and NFST with page references and verification status.
- Academic docs: portal study, literature review (19 verified references), stakeholder requirements, SRS v0.1, Black Book outline.
- Mermaid diagrams: use-case, DFD L0/L1/L2, sequence, activity, component, deployment, planned ER; ER generated from the live schema (`scripts/generate-er.py`).
- Deployment design: `infra/deploy/` (prod overlay, Caddyfile, backup script), validated but not deployed.
- CI: `docs` job (link check, Mermaid render) and an ER-sync check in the stack job; `make er`, `make docs-check`.

## [0.1.0] — 2026-11-28 — Phase 1: Foundation

### Added
- Monorepo layout: `apps/web`, `apps/api`, `apps/ai-service`, `infra`, `docs`, `scripts`, `tests/e2e`.
- **Core API** (Spring Boot 4.2, Java 21):
  - module skeleton for all 15 domain modules, with ArchUnit boundary tests
  - standard response and error envelopes, trace-ID propagation, Spring Security baseline (closed by default, SPA CSRF,
    service-token-authenticated `/internal/**`)
  - Flyway baseline: pgcrypto and vector extensions, an append-only hash-chained `audit_events` table protected by triggers,
    a `jobs` outbox and `processed_messages`
  - REST job dispatcher to the AI service with retries, exponential backoff, a dead-letter state and stale-job requeue;
    the result callback is idempotent and audited
  - `/api/v1/system/status` and local-only AI round-trip diagnostics
  - private S3-compatible bucket bootstrap
- **AI service** (FastAPI, Python 3.11, pinned lockfiles):
  - `POST /v1/jobs` (202 Accepted plus a callback), with callback-URL allow-listing to prevent SSRF
  - a PING job and a stub document pipeline that follows the R§5.5 contract and always routes documents to human review
  - a provider-independent `LlmProvider` interface with a retrieval-only fallback (EN/HI); Gemini is configured as the first provider
  - centralised, versioned prompts
- **Web** (Next.js 16.4):
  - English and Hindi locale routing
  - design tokens (WCAG AA contrast) and a DEMO banner
  - accessible platform-status page with an AI round-trip test
- **Infra**: one-command Docker Compose stack (PostgreSQL 17 + pgvector, Redis 8, RustFS, Mailpit, optional ClamAV) with
  health checks and configurable host ports.
- **Quality**: 14 backend tests, 11 AI-service tests, 13 web unit tests, 14 Playwright E2E and axe accessibility tests
  (desktop and mobile), a smoke-test script, an OpenAPI contract drift check, and a GitHub Actions CI pipeline with a single `ci-ok` gate.
- Documentation set, ADRs, policy-source register and GitHub collaboration templates.
