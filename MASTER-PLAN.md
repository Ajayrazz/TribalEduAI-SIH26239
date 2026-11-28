# MASTER-PLAN.md — TribalEduAI

Status: **Phase 1 complete (2026-11-28)** · next: Phase 2 (blocked on approval of Conflicts 1–6) · Spec: Implementation-Ready Report v1.0 (R) + master prompt

## 1. Architecture (R§3.1 — modular monolith + isolated AI service)

```
Browser (applicant / officer / admin)
   │ HTTPS
Next.js (App Router, TS, Tailwind, shadcn/ui)  ── same-origin /api/* rewrite ──┐
                                                                               ▼
                                Spring Boot 4.2 modular monolith (Java 21, Maven)
   identity · applicant · geography/institution · scheme · application · document
   ai-orchestration · eligibility · workflow · selection · fellowship
   notification · grievance · knowledge · reporting · audit
        │ JPA/Flyway              │ jobs table (outbox) → dispatcher     │ S3 API (presigned)
   PostgreSQL 16 + pgvector       │  REST POST /v1/jobs (202)            RustFS/S3 (private: quarantine/, clean/, derived/)
        │                         ▼            ▲ REST callback /internal/ai/jobs/{id}/result
   Redis (sessions, rate limits)  FastAPI AI service (Python 3.11 container, service-token auth)
                                  OCR · classifier · extractor · flags · RAG ingest/query
                                  ClamAV (scan) · LlmProvider interface (Gemini first; retrieval-only fallback) · embedding model
                                  (RAG chunks/vectors in Postgres pgvector; AI service has its own DB schema `ai`)
   Mailpit (local SMTP sink) · OpenTelemetry → Prometheus/Grafana (Phase 11)
```

Key patterns (R§3.7): transactional outbox, idempotent consumers (`processed_messages`), optimistic locking (`row_version`),
immutable policy versions, private files plus short-lived signed URLs, AI results stored as evidence only, and adapters behind feature flags.

Boundary enforcement: one Maven module with package-per-module. ArchUnit (or Spring Modulith) tests block cross-module
access to repositories and internals, so modules talk only through application services or events.

## 2. Repository layout (R§3.5)

```
tribaleduai/
  apps/web/          Next.js
  apps/api/          Spring Boot (Flyway migrations in src/main/resources/db/migration)
  apps/ai-service/   FastAPI
  infra/docker-compose.yml · infra/nginx/ · infra/monitoring/
  docs/  (10 spec docs + reference/ report copy + adr/)
  scripts/ (seed, demo-reset, dev helpers)
  tests/contract/ · tests/e2e/ (Playwright)
  .env.example · README.md · MASTER-PLAN.md · TASK-TRACKER.md · DECISIONS.md · PROJECT-CONTEXT.md · CHANGELOG.md
```

## 3. Data model (report R§4 as the base, plus prompt additions, with names reconciled in DECISIONS D-011)

| Domain | Tables |
|---|---|
| Identity | users, roles, permissions, role_permissions, user_roles(scope_type, scope_id), sessions*/refresh, login_events |
| Reference | states, districts, institutions |
| Applicant | applicant_profiles (sensitive cols encrypted), applicant_profile_history, bank_details (encrypted + masked) |
| Scheme | schemes, scheme_versions (immutable when PUBLISHED), form_schemas, document_requirements, eligibility_rule_sets, workflow_definitions (stages in config), scheme_version_approvals |
| Application | applications(status, current_stage, row_version), application_snapshots (immutable at submit/resubmit), idempotency_keys |
| Documents/AI | application_documents (versioned, supersedes_id), document_ai_results, document_review_values, ai_jobs |
| Eligibility | eligibility_evaluations (input_snapshot, rule_set hash, evaluator_version, kind = PRELIMINARY / OFFICIAL) |
| Workflow | workflow_events (append-only), review_assignments, verification_records (per stage), deficiencies, deficiency_responses |
| Selection | committee_assessments, decisions (append-only, superseding) |
| Award/Fellowship | awards, fellowship_milestones, progress_reports, payment_status_records (status ledger only) |
| Comms | notifications, notification_templates, outbox_events, processed_messages |
| Grievance | grievances, grievance_events |
| Knowledge | guideline_documents (approval_status), guideline_chunks (vector) |
| Audit | audit_events (append-only, hash-chained, separate DB role with INSERT only) |

Conventions (R§4.1, R§4.6): UUID PKs, TIMESTAMPTZ in UTC, money stored as `amount_minor BIGINT` plus a currency code, enums enforced by CHECK constraints, JSONB only for scheme-defined data (stable query dimensions get typed columns), and non-sequential public reference numbers (`TEA-26-27-8F4K2`).

## 4. API boundaries (R§7)

`/api/v1` · JSON envelope `{data, meta.traceId}` / `{error{code,message,fieldErrors,traceId}}` · cursor pagination ·
`Idempotency-Key` on submit and other commands · `If-Match`/`rowVersion` on edits · OpenAPI generated and committed.

| Area | Endpoints (abbrev.) | Who |
|---|---|---|
| auth | register, login, logout, verify, password-reset, `GET /me` | public / any |
| catalogue | `GET /schemes`, `GET /schemes/{id}/versions/{vid}` | public |
| applicant | `/profile`, `/applications` CRUD (draft), `/submit`, `/documents/upload-session`, `/complete`, `/eligibility/preview`, `/deficiencies/{id}/respond`, `/timeline` | owner |
| officer | `/work-queue`, `/applications/{id}/reviews`, `/verifications`, `/deficiencies`, `/forward`, `/documents/{id}/review-values` | scoped officer |
| selection | `/committee-assessments`, `/decisions` | committee / approver |
| fellowship | `/awards`, `/milestones`, `/progress-reports`, `/payment-status` | fellowship admin / beneficiary |
| grievance | `/grievances` (+ assign, respond, escalate, resolve) | owner / grievance officer |
| assistant | `POST /assistant/ask` (rate limited) | any authenticated + public catalogue scope |
| admin | `/admin/schemes`, `/admin/scheme-versions/{id}/{validate,submit-review,approve,publish}`, `/admin/rule-sets/{id}/dry-run`, `/admin/knowledge`, `/admin/users`, `/admin/dashboard`, `/admin/audit` | scheme admin / sysadmin / auditor |
| internal | `/internal/ai/jobs/{id}/result` (service token or mTLS; never reachable from the browser) | AI service |

## 5. AI pipeline

**Documents (R§5.2):** quarantine → magic-byte + MIME + size/page limits → ClamAV → PyMuPDF/Pillow/OpenCV preprocessing
→ rules + lightweight classifier → PaddleOCR (Tesseract fallback) → field extractors per doc type → deterministic
normalisers → per-field/per-doctype calibrated thresholds → consistency checks vs profile → flags → `REVIEW_REQUIRED|EXTRACTED|FAILED`.
Output follows the R§5.5 contract (jobId, documentId, pipelineVersion, modelVersion, class+confidence, fields[] with evidence bbox, flags[]).
Failures never delete the original, and a manual processing path always exists (R§5.10).

**RAG (R§5.7):** an approved document is checksummed and its metadata recorded, then parsed (OCR if scanned) and chunked by section.
Chunks are embedded with a multilingual model and stored in pgvector. At query time the system resolves scheme and year, retrieves the top-k chunks
with metadata filters, reranks them and builds an evidence-only prompt. The answer is checked against its citations, and the assistant abstains when evidence is weak.
LLM calls go through a provider adapter, and a retrieval-only mode works with no LLM at all.

**Evaluation (R§5.9):** a labelled synthetic test set, field-level exact/normalised match, ECE calibration, a RAG citation-validity
set and prompt-injection tests. Results are written to `docs/ai-eval/`.

## 6. Security model (R§8)

- Spring Security. Passwords hashed with Argon2id. Server-side sessions in Redis using HttpOnly, Secure, SameSite=Lax cookies and CSRF tokens. Sessions are revocable (FR-AUTH-04).
  MFA (TOTP) is required for privileged roles (P1).
- Authorisation combines RBAC with scope checks: an `@PreAuthorize` policy service checks role, scheme, jurisdiction and assignment on **every** object.
  Missing access returns 404 so resource existence doesn't leak. Denials are audited.
- Separation of duties: sysadmin ≠ scheme approver ≠ decision authority. A scheme version needs dual approval before publishing, and no one can act on their own application.
- Files: a server-generated key, private buckets, quarantine, scanning, `Content-Disposition: attachment`, and signed URLs that expire after 5 minutes or less.
- Data: sensitive columns (DOB, bank account, certificate numbers) are encrypted at the application level with AES-GCM and a key from the environment or a secrets manager. Display is masked.
  Logs are redacted. No Aadhaar is stored.
- Audit: an append-only table with a hash chain and an INSERT-only DB role, covering logins, file access, role changes, publishing, evaluations, deficiencies, decisions and exports.
- CI: lint, typecheck, tests, dependency scan, secret scan (gitleaks), image scan, and generation of an SBOM (a list of every component in each build).

## 7. Phases (prompt §23, mapped to report R§10.2)

| # | Phase | Report phase | Exit criteria |
|---|---|---|---|
| 0 | Docs & planning | P0 | Plan approved; open decisions answered |
| 1 | Foundation | P1 | `docker compose up` brings up all services healthy; web → api → db → ai round trip works; CI is green |
| 2 | Auth, RBAC, profiles, institutions | P1/P2 | IDOR tests pass; roles are scoped; profile history is kept |
| 3 | Scheme management + catalogue | P2 | Version lifecycle with dual approval; published versions immutable; catalogue shows only published versions |
| 4 | Applications (draft/submit/upload) | P2/P3 | Draft can be resumed; submit is idempotent; snapshot is pinned to its version; uploads quarantined |
| 5 | AI document intelligence | P3 | Synthetic document yields traceable extraction; low confidence creates a review task; review UI built |
| 6 | Eligibility engine | P4 | Golden + boundary tests pass; replay output is byte-identical; three-valued logic proven |
| 7 | Scrutiny workflow | P4 | Multi-stage scrutiny with deficiency loop; invalid transitions rejected and audited |
| 8 | Selection & fellowship | P4/P5 | Only the authority can decide; award → milestones → completion lifecycle works |
| 9 | AI assistant (RAG) | P6 | Answers cite sources; unsupported questions get an abstention; EN + HI |
| 10 | Notifications, grievances, analytics | P5 | Outbox delivery with retries; grievance lifecycle; dashboard (DEMO label) |
| 11 | Security, QA, deployment, demo | P7 | Release checklist R§10.9 met; demo reset repeatable |

The report's advice (R§10.1) is to ship a thin vertical slice early. By the end of Phase 4, one scheme should work end to end
with stub AI, and later phases make each stage deeper.

## 7b. Capstone alignment (added 2026-11-28)
The project is also a final-year capstone. All 25 academic activities are tracked in CAPSTONE-PROJECT-TRACKER.md with a
requirement → module → files → tests → evidence matrix. Two scope additions came from the capstone requirements:
**Phase 5b — Fraud & duplicate detection** (new `integrity` module; deterministic first, officer review only) and
**Phase 6b — Scheme recommendation** (deterministic preliminary evaluation + cited LLM explanation).
An **academic track** (research, SRS, diagrams, wireframes, Black Book, paper) runs in parallel with development, and each
document is written from real implementation evidence.

## 9. Team structure and timeline (the demo date is not confirmed, so durations are relative)

**Workstreams (R§10.4), each owning a part of the code through CODEOWNERS:**
FE-A applicant portal · FE-B officer and admin portals · BE-A identity, scheme, application, documents · BE-B eligibility, workflow,
selection, fellowship, grievance · AI OCR/RAG service · OPS compose, CI, seeds, E2E · POLICY guideline source pack and rule transcription.

**How parallel work stays conflict-free:** API contracts are merged first (D-027). The frontend develops against a mock server
generated from the OpenAPI spec (Prism), and the backend develops against a stub of the AI service. Each module owns its own
Flyway migration range (`V1xx` identity, `V2xx` scheme, …) so migrations never collide.

| Milestone | Contents | Est. (team of 6–7) |
|---|---|---|
| **M0** Plan approved | Conflicts resolved, LLM provider confirmed | now |
| **M1** Foundation | Phase 1 complete; contracts v0.1 for auth, scheme and application; policy source pack collected | ~1 week |
| **M2 Thin end-to-end slice** ★ | Register → profile → Post-Matric catalogue → draft → upload (stub OCR) → submit → official eligibility → single-stage scrutiny → deficiency → approval → applicant timeline, with audit | +2 weeks |
| **M3** Full workflow | Multi-stage scrutiny, committee, NFST fellowship lifecycle, notifications, grievances | +2 weeks |
| **M4** Real AI | PaddleOCR extraction and review UI, RAG assistant with citations (EN/HI), AI evaluation report | +2 weeks (can start in parallel at M1) |
| **M5** Demo-ready | Dashboards, security, a11y and E2E hardening, seed and demo reset, one-command start, demo script | +1–2 weeks |

★ M2 is the top priority: we get a credible working lifecycle before any advanced feature. Everything after M2 is depth.
These estimates assume part-time hackathon effort and will be adjusted once the demo date is set.

## 8. Phase 1 — detailed plan (✅ delivered 2026-11-28; see CHANGELOG 0.1.0)

1. Java 21 (already installed: Temurin 21.0.7). `git init`, `.gitignore`, `.editorconfig`, `.env.example` (R Appendix B with Rabbit removed and LLM vars added), README, CHANGELOG.
   GitHub: CODEOWNERS, PR and issue templates, a branch-protection guide (you apply the settings on GitHub).
2. **infra/docker-compose.yml:** postgres (pgvector), redis, minio + bucket init, mailpit, api, web, ai-service. ClamAV is under an optional `scan` profile.
   Every service has a health check and a named volume. `make up` / `make reset-demo` helpers. **The goal: an evaluator runs one command.**
3. **apps/api:** Spring Boot 4.2 on Java 21 with Maven wrapper; web, security, data-jpa, validation, actuator, flyway, data-redis, session, springdoc.
   Package skeleton for each module, the error envelope, a traceId filter, an ArchUnit boundary test, and Flyway `V001__baseline.sql`
   (pgcrypto, vector, `audit_events`, `jobs`, `processed_messages`; timestamped versions, D-033). Job dispatcher skeleton. Testcontainers integration tests.
4. **apps/web:** Next.js (App Router, TS strict), Tailwind, shadcn/ui, design tokens, built-in [lang] dictionaries (en/hi, D-020r), an `/api` rewrite, a health page, ESLint,
   Prettier, Vitest and a Playwright smoke test.
5. **apps/ai-service:** FastAPI on Python 3.11, pinned with pip-tools. `/health`, `POST /v1/jobs` (stub that returns a canned R§5.5 result through the callback),
   service-token auth, the `LlmProvider` interface with a `RetrievalOnlyProvider` (no real LLM in Phase 1), centralised settings/prompts module, ruff and pytest.
6. Round-trip check: the web health page calls the API, which checks DB, Redis and MinIO, then sends a job to the AI service and receives the stub result through the callback.
7. CI (GitHub Actions), with one job per app on path filters: Maven verify; web lint/typecheck/test; ruff/pytest; `docker compose config`; gitleaks; Dependabot.
8. Docs: the 10 `docs/` files taken from the report, `docs/api/*.json` OpenAPI v0.1 (health and jobs contract), `docs/adr/`, and `docs/setup/<module>.md` for each app.
9. Start `docs/policy-sources/` with a source register template (D-029). Collecting the actual guidelines is a POLICY-workstream task that runs in parallel.

**Phase 1 does not include:** authentication, business tables, OCR models or any UI beyond a shell and health page.
