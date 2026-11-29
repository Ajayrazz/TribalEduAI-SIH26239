# TASK-TRACKER.md — TribalEduAI

Legend: ☐ todo · ◐ in progress · ☑ done · ⏸ blocked (see DECISIONS) · FR/NFR IDs from report §2

## Phase 0 — Documentation & planning
- ☑ T0.1 Read the full report (35 pages, sections 01–10 + appendices A–F)
- ☑ T0.2 PROJECT-CONTEXT.md (product understanding, data sources, data flow)
- ☑ T0.3 MASTER-PLAN.md (architecture, data model, API, AI, security, phases)
- ☑ T0.4 DECISIONS.md (accepted, proposed, conflicts, open decisions)
- ☑ T0.5 TASK-TRACKER.md
- ☑ T0.6a LLM provider decided: Gemini first (OD-P02)
- ☑ T0.6b Conflicts 1–6, C-10, C-11 approved individually (2026-11-28)
- ☑ T0.7 docs/ set of 10 files (done in T1.10)
- ☐ T0.8 User adds the report PDF to docs/reference/ (OD-P01)

## Phase 1 — Foundation (NFR-PORT-01, NFR-MAINT-01, R§3.10) — ☑ complete 2026-11-28
- ☑ T1.0 Java 21 (already installed); CODEOWNERS, PR and issue templates, Dependabot. Branch protection: user applies it on GitHub (see below)
- ☑ T1.1 .gitignore, .env.example, README, CONTRIBUTING, CHANGELOG
- ☑ T1.2 docker-compose: pgvector/pg17, redis 8, RustFS (D-031), mailpit, clamav (profile), configurable ports; make up / smoke / reset-demo
- ☑ T1.3 Spring Boot 4.2 skeleton: 15 module packages + audit/jobs/system/shared, envelopes, trace IDs, security baseline, springdoc
- ☑ T1.4 Flyway baseline (pgcrypto, vector, hash-chained append-only audit_events, jobs outbox, processed_messages); REST dispatcher with retry, backoff, DLQ and stale requeue
- ☑ T1.5 ArchUnit boundary tests; Testcontainers integration tests (14 backend tests)
- ☑ T1.6 Next.js 16.4: design tokens, shadcn/ui, en/hi routing, DEMO banner, status page (13 unit tests)
- ☑ T1.7 FastAPI: /health, POST /v1/jobs (202 + callback, SSRF-safe), DocumentResult contract, LlmProvider + retrieval-only fallback, pinned deps (11 tests)
- ☑ T1.8 Round trip web → api → db/redis/storage/ai → callback: `make smoke` 11/11, Playwright + axe 14/14
- ☑ T1.9 GitHub Actions CI: path-filtered api/web/ai jobs, gitleaks, full-stack smoke + contracts + E2E, `ci-ok` gate
- ☑ T1.10 docs/: 10 spec docs, OpenAPI contracts, 4 ADRs, per-module setup guides, policy-source register
- ☐ T1.11 Repo owner: enable branch protection on `main` (require PR, 1 review, status check `ci-ok`)
- ◐ T1.12 POLICY workstream: 8 official documents collected + rules transcribed (docs/policy-sources); **second-person review pending**; missing items listed in SOURCE-REGISTER

## Academic track (CAP-xx, runs in parallel; see CAPSTONE-PROJECT-TRACKER.md)
- ◐ A1 Portal study (public pages done; logged-in screens/NOS pending): SIH PS, NSP, MoTA, DBT Tribal, NFST, NOS (CAP-01) → docs/academic/01-portal-study.md
- ◐ A2 Literature review (19 verified refs; expand) + gap analysis + comparison matrix with verified references (CAP-02)
- ◐ A3 Stakeholder requirements (draft; role approval pending), user journeys, permission matrix (CAP-03)
- ◐ A4 Full SRS (v0.1 draft) (CAP-04)
- ◐ A5 Diagrams as Mermaid (14 render; extend per phase) in docs/diagrams: use case, DFD L0/L1/L2, activity, sequence, component (CAP-08)
- ☑ A6 ER diagram generated from the real schema + CI sync check (CAP-07)
- ☐ A7 Wireframes for 11 screen groups before each UI phase (CAP-06)
- ◐ A8 Black Book outline; chapters written as evidence becomes available (CAP-23)
- ☐ A9 Presentation + demo video after M2 (CAP-24) · A10 Research paper draft (CAP-25)
- ☐ A12 Deployment design → ☑ docs/deployment (validated, not provisioned); hosting/cost review pending
- ☐ A11 Update MENTOR-PROGRESS-REPORT + WEEKLY-PROGRESS-LOG every week

## Phase 2 — Auth, RBAC, profiles (FR-AUTH-01..05, FR-PROF-01) — ☑ implemented and tested 2026-11-29 (PR pending review)
- ☑ Register / verify email (OTP) / login / logout / password reset · Argon2id · Redis-indexed sessions · CSRF · rate limits · lockout · diagnostics off by default (TD-01)
- ☑ 12 roles, scoped grants, separation of duties, admin-created officers, session revocation, ACCESS_DENIED audit
- ☑ States / districts / institutions reference data (+ DEMO seed)
- ☑ Applicant profile (encrypted DOB, IFSC + last 4, Aadhaar declaration, completeness, history, optimistic locking)
- ☑ Admin user management UI · login activity in audit log · IDOR-safe `/me` design + tests
- ☑ SMS provider interface + DEMO stub (no real delivery)
- ☐ (P1) TOTP MFA for privileged roles · CSP header (TD-06) · localise field-format messages (TD-08)

## Phase 3 — Scheme management (FR-SCH-01/02/03) — ☑ implemented and tested 2026-11-29 (PR pending review)
- ☑ Scheme + version lifecycle DRAFT→IN_REVIEW→PUBLISHED→RETIRED, dual approval (author ≠ submitter ≠ approver), immutability trigger, one published version per year
- ☑ Configuration sections with server validation: form schema · document requirements · workflow stages (canReject) · rule DSL v1.0 with source + verification on every rule · source URI + SHA-256
- ☑ Public catalogue (search, year/type/availability filters, OPEN/UPCOMING/CLOSED in IST), scheme detail with sources, verification badges, stages, checksum and content hash
- ☑ Admin UI: scheme list/create, new version (blank or copy), JSON section editor, readiness check, submit, approve with acknowledgement, return with notes, retire, review trail
- ☑ Post-Matric (ST) DEMO configuration transcribed from SRC-001 and seeded **IN_REVIEW only** (D-054)
- ☐ **Team task:** second person checks PMS-ST against the PDF and approves it as scheme.admin2 (or returns it with notes)
- ☐ NFST configuration (C-11: after the Post-Matric workflow, M2) · Top Class Institute list for PMS-R07 (SOURCE-REGISTER "not yet collected")
- ☐ (P2) Structured form/rule builder UI instead of JSON sections (TD-10)

## Phase 4 — Applications (FR-APP-01..03, FR-DOC-01/02)
- ☐ Dynamic form renderer · autosave draft · field validation (server = authority)
- ☐ Upload session → presigned PUT → complete → quarantine → enqueue
- ☐ Submit (Idempotency-Key, snapshot, reference number, receipt PDF)
- ☐ Document versioning (supersedes_id)

## Phase 5 — AI document intelligence (FR-AI-01/02)
- ☐ Preprocess · classify · OCR · extractors (ST cert, income, marksheet, admission, bank proof)
- ☐ Normalisers · confidence thresholds per field · mismatch flags · review tasks
- ☐ Officer document review UI (machine vs human values distinct)
- ☐ Synthetic document generator plus labelled eval set · eval report

## Phase 5b — Fraud & duplicate detection (CAP-18, new module `integrity`)
- ☐ Deterministic checks: same document SHA-256 across applicants, duplicate applicant identity, certificate-number collisions, conflicting personal data, bank reference reuse (if legally permitted, OD-P17)
- ☐ Statistical anomaly flags (after enough synthetic data); every flag → officer review task, never automatic rejection
- ☐ Officer UI: flag explanation + disposition recorded and audited

## Phase 6 — Eligibility engine (FR-ELG-01/02)
- ☐ DSL schema plus validator (operators R§6.6) · three-valued evaluator · fact provenance
- ☐ Evaluation persistence/replay · PRELIMINARY vs OFFICIAL · explanation UI
- ☐ Golden, boundary and property tests

## Phase 6b — Scheme recommendation (CAP-16)
- ☐ Deterministic PRELIMINARY evaluation of the profile against every published scheme → ranked "may be relevant" list with reasons and missing information
- ☐ Optional LLM explanation in plain language (Gemini, cited, never overrides the engine)

## Phase 7 — Scrutiny workflow (FR-WF-01/03)
- ☐ State machine with guards · stage routing · assignments · work queue
- ☐ Deficiency → response loop · verification records · timeline (redacted for applicant)

## Phase 8 — Selection & fellowship (FR-WF-02, FR-FEL-01)
- ☐ Committee assessments · decision endpoint (approver only, reason, confirm step)
- ☐ Awards · milestones · progress reports · payment status ledger · completion

## Phase 9 — RAG assistant (FR-RAG-01)
- ☐ Knowledge doc approval workflow · ingest/chunk/embed · filtered retrieval · citations · abstention
- ☐ EN/HI · prompt-injection and leakage tests · citation eval set

## Phase 10 — Notifications, grievances, analytics (FR-NOT-01, FR-GRV-01, FR-REP-01)
- ☐ Outbox notifications (in-app, email) with retries · templates (en/hi)
- ☐ Grievance lifecycle (7 states) · escalation
- ☐ Dashboards (role-scoped, min aggregation thresholds, DEMO banner) · audit viewer · downloadable CSV/PDF reports (CAP-13)

## Phase 11 — Hardening & demo (R§10.9)
- ☐ E2E suites · security tests · load smoke · a11y pass · observability
- ☐ Seed + demo reset · demo accounts per role · demo script (R§10.8) · backup/restore drill
- ☐ Cloud deployment (target per OD-P13), dev/test/prod configs, monitoring, backups (CAP-22) · UAT per role (CAP-21)
