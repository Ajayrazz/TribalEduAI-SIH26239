# CAPSTONE-PROJECT-TRACKER.md — TribalEduAI (SIH26239)

Tracks all **25 capstone activities** against the real implementation. This is the single source for academic progress.
Engineering task detail lives in [TASK-TRACKER.md](TASK-TRACKER.md).

**Last update:** 2026-11-28 (documentation and research session, branch `docs/capstone-research-srs-diagrams`) · Base: commit `9a6038a` (Phase 1), CI run `46152195579` green.

### Status rules
`NOT_STARTED` · `PLANNED` (designed or documented, no code) · `IN_PROGRESS` · `PARTIALLY_COMPLETED` (some sub-parts done and verified) ·
`IMPLEMENTED` (code done, testing incomplete) · `TESTING` · `COMPLETED` (implemented, integrated and tested, with evidence) · `BLOCKED`.
A feature is never COMPLETED because a screen exists. Completion % is an estimate of the **verified** share of the activity's scope.

### Overall progress
Unweighted mean of the 25 activities below: **≈ 28%** (2026-11-29). History: ≈ 12% (28 Nov audit) → ≈ 22% (28 Nov, Tracks A/B research and design)
→ ≈ 28% (29 Nov, Phase 2 identity). The first business capability now works end to end: registration with email OTP, login, scoped roles and the applicant
profile. Schemes, applications and the verification workflow are next (milestone M2).

---

## Phase 1 — Research and requirement analysis

| ID | Requirement | Module | Pri | Status | % | Implementation / evidence | Files | Testing | Pending | Updated |
|---|---|---|---|---|---|---|---|---|---|---|
| CAP-01 | Study PS 26239 and existing portals (SIH PS, NSP, MoTA, DBT Tribal, NFST, NOS) | Research | P0 | PARTIALLY_COMPLETED | 70 | Verified SIH26239 text; public pages of NSP, DBT Tribal, NFST and NOS portals; workflow synthesised from official guidelines; limitations L1–L7; facts tagged [V]/[A]. Scope observation: the PS emphasises NFST/NOS (MoTA-run). | docs/academic/01-portal-study.md | link + render checks | Logged-in screens not studied; NOS guideline not collected; stakeholder validation | 2026-11-28 |
| CAP-02 | Literature review and gap analysis + comparison matrix | Research | P0 | PARTIALLY_COMPLETED | 50 | 19 references, each verified online (DOI/arXiv/official URL); review across 6 themes; gaps G1–G6; comparison matrix of 4 portals vs TribalEduAI | docs/academic/02-literature-review.md | link check | Expand with more peer-reviewed Indian e-governance studies (same verification rule) | 2026-11-28 |
| CAP-03 | Stakeholder and user requirement gathering (9 stakeholder groups) | Requirements | P0 | PARTIALLY_COMPLETED | 60 | 12 stakeholders mapped to official roles (PMS INO/District/State, NFST university/Ministry/committee); per-role requirements; journey; permission matrix (PROPOSED) | docs/academic/03-stakeholder-requirements.md | n/a | Role model approval (Conflicts 1–2, 6); no interviews conducted | 2026-11-28 |
| CAP-04 | Software Requirements Specification (SRS) | Requirements | P0 | PARTIALLY_COMPLETED | 60 | SRS v0.1 (IEEE 830/29148 headings): scope, objectives, constraints, 28 FRs with status, interfaces, NFRs, 12 use cases, acceptance criteria AC-1…9 | docs/academic/04-SRS.md | n/a | Finalise after conflict approval; team/mentor review | 2026-11-28 |

## Phase 2 — System design and architecture

| ID | Requirement | Module | Pri | Status | % | Implementation / evidence | Files | Testing | Pending | Updated |
|---|---|---|---|---|---|---|---|---|---|---|
| CAP-05 | Finalise tech stack and architecture | Architecture | P0 | IMPLEMENTED | 90 | Stack chosen, documented and **running**; component diagram (as built); deployment architecture (single VM, Caddy, backups) with validated configs | MASTER-PLAN.md §1, docs/SYSTEM-ARCHITECTURE.md, docs/diagrams/component.md, docs/deployment/DEPLOYMENT-ARCHITECTURE.md | Smoke 11/11; CI green; `compose config` + `caddy validate` OK | PaddleOCR/OpenCV/Gemini validation in Phases 5 and 9 | 2026-11-28 |
| CAP-06 | UI/UX wireframes (11 screen groups) | UI/UX | P0 | PLANNED | 10 | Information architecture, design tokens and component standards are defined and applied to two screens (home, status). **No wireframes yet.** | docs/UI-UX-SPECIFICATION.md, apps/web/src/app/globals.css | axe on the 2 existing screens | Wireframes for the 11 screen groups (no Figma claimed) | 2026-11-28 |
| CAP-07 | Database schema and ER diagram | Database | P0 | PARTIALLY_COMPLETED | 50 | 12 tables implemented (identity, roles, OTPs, reference data, profiles, history, audit, jobs); ER generated from the live schema with CI drift check; planned ER for the rest | docs/diagrams/er-current.md (generated), er-planned.md, migrations V20261128120000, V20261128160000 | generate-er --check OK | Scheme/application/workflow tables (Phases 3–8) | 2026-11-29 |
| CAP-08 | API design, DFD, use-case, activity, sequence, component diagrams | Design | P0 | PARTIALLY_COMPLETED | 60 | OpenAPI contract now 22 paths (auth, me, profile, admin users, reference, system) with drift check; Mermaid diagrams (14); OTP sequence implemented as designed | docs/api/*, docs/diagrams/*, docs/API-SPECIFICATION.md | contracts + Mermaid render | Examples per endpoint; diagrams for later phases | 2026-11-29 |

## Phase 3 — Core application development

| ID | Requirement | Module | Pri | Status | % | Implementation / evidence | Files | Testing | Pending | Updated |
|---|---|---|---|---|---|---|---|---|---|---|
| CAP-09 | Registration, login, OTP, password reset, RBAC, sessions, auth logs | identity, applicant | P0 | TESTING | 85 | **Implemented and tested end to end:** email registration, hashed single-use email OTP, Argon2id login with lockout, password reset (revokes all sessions), Redis sessions (HttpOnly/SameSite cookie), 12 scoped roles with separation of duties, admin-created officers, audit of every auth event, profile management (encrypted DOB, masked bank reference). SMS = interface + DEMO stub. Aadhaar not collected (C-10). | apps/api/.../identity/**, applicant/**, reference/**, notification/**, shared/{crypto,ratelimit,security}; apps/web/src/components/{auth,profile,admin}; migration V20261128160000 | API 23 new tests; web 5 new; E2E 18 new; axe 0 violations | MFA/TOTP for privileged roles (P1); CSP header; real SMS provider (needs authorisation) | 2026-11-29 |
| CAP-10 | Scholarship discovery, dynamic forms, drafts, submission, uploads, OCR, tracking, deficiency, resubmission | scheme, application, document | P0 | PLANNED | 5 | Private storage bucket and async document-job pipeline exist; design documented | apps/api/.../shared/storage/ObjectStorageConfig.java, apps/api/.../jobs/* | job pipeline tests | All features | 2026-11-28 |
| CAP-11 | Fellowship application and progress tracking | fellowship | P1 | PLANNED | 0 | Design only (awards, milestones, progress reports, payment status ledger) | docs/DATABASE-DESIGN.md | — | All | 2026-11-28 |
| CAP-12 | Multi-level officer verification and approval | workflow, selection | P0 | PLANNED | 0 | State machine and multi-stage design (Conflict 5 pending); audit log ready for workflow events | PROJECT-CONTEXT.md §9, apps/api/.../audit/* | audit tests | All | 2026-11-28 |
| CAP-13 | Admin dashboard, analytics, downloadable reports | reporting | P1 | PLANNED | 0 | A platform **status** page exists. It is **not** the analytics dashboard. | — | — | All | 2026-11-28 |
| CAP-14 | Notifications and grievance management | notification, grievance | P1 | PLANNED | 0 | Local email sink (Mailpit) running; grievance states defined | infra/docker-compose.yml | — | All | 2026-11-28 |
| CAP-15 | Multilingual interface (EN, HI; extensible to tribal languages) | web i18n | P1 | PARTIALLY_COMPLETED | 40 | EN/HI for all Phase 2 screens; localised API error codes; Hindi notification email templates; path-preserving language switch; key-parity tests. **No tribal language yet.** | apps/web/src/i18n/*, apps/api/src/main/resources/i18n/* | unit + E2E (Hindi login) | Localise field-format messages (TD-08); chatbot languages | 2026-11-29 |

## Phase 4 — AI and intelligent features

| ID | Requirement | Module | Pri | Status | % | Implementation / evidence | Files | Testing | Pending | Updated |
|---|---|---|---|---|---|---|---|---|---|---|
| CAP-16 | AI eligibility check and scheme recommendation | eligibility, knowledge | P1 | PLANNED | 0 | Deterministic rule engine designed (three-valued logic, PRELIMINARY/OFFICIAL, NEEDS_VERIFICATION) | docs/ELIGIBILITY-ENGINE.md | — | Engine plus recommendation layer (deterministic matching + LLM explanation) | 2026-11-28 |
| CAP-17 | OCR-based document verification | ai-service, aiorchestration | P0 | PARTIALLY_COMPLETED | 10 | Output contract (R§5.5), async job and callback path, and a stub that always routes to human review are working end to end. **No OCR engine yet.** | apps/ai-service/app/contracts.py, app/jobs.py | 6 job tests + round-trip E2E | Preprocessing, PaddleOCR, classification, extraction, comparison, confidence, review UI, evaluation set | 2026-11-28 |
| CAP-18 | Fraud and duplicate application detection | integrity (new) | P1 | NOT_STARTED | 0 | Not in the original plan; added by this audit (see roadmap) | — | — | Deterministic duplicate checks, then statistical anomaly flags; officer review | 2026-11-28 |
| CAP-19 | AI chatbot (Gemini + RAG) | ai-service, knowledge | P1 | PARTIALLY_COMPLETED | 10 | Provider-independent interface, retrieval-only fallback with citations and abstention (EN/HI), centralised versioned system prompt | apps/ai-service/app/llm/*, app/prompts/* | 4 unit tests | Corpus ingestion, embeddings, retrieval, Gemini adapter, chat UI, evaluation | 2026-11-28 |

## Phase 5 — Testing and deployment

| ID | Requirement | Module | Pri | Status | % | Implementation / evidence | Files | Testing | Pending | Updated |
|---|---|---|---|---|---|---|---|---|---|---|
| CAP-20 | Unit and integration testing | all | P0 | IN_PROGRESS | 30 | 66 automated unit/integration tests (API 37, web 18, AI 11) + 32 E2E + 11 smoke checks, all passing; auth, RBAC, profile, IDOR, rate limiting covered | apps/api/src/test, apps/web/src/**/__tests__, tests/e2e | see TESTING-AND-DEFECT-REGISTER.md | Tests for schemes, applications, workflow, AI | 2026-11-29 |
| CAP-21 | UAT and bug fixing (role-based scenarios, defect tracker) | QA | P0 | IN_PROGRESS | 10 | 18 real defects logged with root cause, fix and retest (7 found in Phase 2, incl. a missing HttpOnly flag on the session cookie) | TESTING-AND-DEFECT-REGISTER.md | — | Role-based UAT scripts once workflows exist | 2026-11-29 |
| CAP-22 | Cloud deployment with CI/CD | DevOps | P1 | PARTIALLY_COMPLETED | 45 | Dockerised services, health checks, CI green; **single-VM design** (provider-independent) with validated prod overlay, Caddyfile and backup script; sizing measured. **Nothing provisioned.** | infra/, infra/deploy/*, docs/deployment/DEPLOYMENT-ARCHITECTURE.md | config validation only | Hosting choice + cost review; deploy job; monitoring; restore drill | 2026-11-28 |

## Phase 6 — Academic documentation

| ID | Requirement | Module | Pri | Status | % | Implementation / evidence | Files | Testing | Pending | Updated |
|---|---|---|---|---|---|---|---|---|---|---|
| CAP-23 | Project report (Black Book, 33 sections) | Academic | P0 | PLANNED | 5 | Outline mapping all 33 sections to repo evidence; confirmed LPU details; placeholders for unconfirmed items | docs/academic/black-book/OUTLINE.md | n/a | LPU template; team details; write chapters as evidence exists | 2026-11-28 |
| CAP-24 | Final presentation and demo video | Academic | P0 | NOT_STARTED | 0 | — | — | n/a | After milestone M2 (first end-to-end slice) | 2026-11-28 |
| CAP-25 | Research paper draft | Academic | P2 | NOT_STARTED | 0 | — | — | n/a | Topic choice; experiments need real evaluation data (OCR accuracy, RAG citation validity) | 2026-11-28 |

---

## Traceability matrix (requirement → implementation → evidence)

Only rows with real artefacts list files. "—" means nothing exists yet.

| Academic requirement | Technical module | Implementation files | API / DB components | Test cases | Evidence | Status |
|---|---|---|---|---|---|---|
| Architecture & stack (CAP-05) | all | infra/docker-compose.yml, apps/*/Dockerfile | 7 containers | SMK-01…11, E2E-03 | `make smoke` 11/11; CI run 46152195579 | IMPLEMENTED |
| Audit trail (supports CAP-12, CAP-09) | audit | apps/api/src/main/java/in/tribaleduai/api/audit/AuditService.java | table `audit_events` + triggers | TC-API-006, TC-API-012 | hash chain verifies; UPDATE/DELETE rejected | IMPLEMENTED (foundation) |
| Async AI processing (supports CAP-17, CAP-19) | jobs, ai-service | apps/api/.../jobs/*, apps/ai-service/app/jobs.py | `jobs`, `processed_messages`; `POST /v1/jobs`, `POST /internal/ai/jobs/{id}/result` | TC-API-011…013, TC-AI-02…07 | E2E round trip SUCCEEDED | IMPLEMENTED (stub pipeline) |
| Security baseline (supports CAP-09) | shared.security | SecurityConfig.java, InternalServiceTokenFilter.java | CSRF, service token | TC-API-003…005 | 401/403 envelopes | IMPLEMENTED (no accounts yet) |
| Multilingual UI (CAP-15) | web i18n | apps/web/src/i18n/*, src/proxy.ts | — | TC-WEB-01…08, E2E-02 | /hi renders with lang="hi" | PARTIALLY_COMPLETED |
| Accessibility (NFR, CAP-06) | web | globals.css, layout.tsx, status-chip.tsx | — | E2E-04…07, TC-WEB-12…13 | axe: 0 violations on 3 pages, desktop and mobile | PARTIALLY_COMPLETED |
| API documentation (CAP-08) | api, ai-service | docs/api/*.json, scripts/check-contracts.sh | springdoc `/v3/api-docs` | CI `make contracts` | no drift | PARTIALLY_COMPLETED |
| Diagrams (CAP-07, CAP-08) | docs | docs/diagrams/*.md, scripts/generate-er.py, scripts/check-mermaid.mjs | live schema (information_schema) | CI docs job, ER --check | 14/14 render; ER matches Flyway 20261128120000 | PARTIALLY_COMPLETED |
| Policy rules for pilot schemes (input to CAP-10/16) | policy-sources | docs/policy-sources/{SOURCE-REGISTER,POST-MATRIC-ST,NFST}.md, files/ | — | second-person review pending | 8 official PDFs with SHA-256; rules with page refs | PARTIALLY_COMPLETED |
| Research and requirements (CAP-01…04) | academic | docs/academic/01…04 | — | link check | verified references; SRS v0.1 | PARTIALLY_COMPLETED |
| LLM provider abstraction (CAP-19) | ai-service llm | app/llm/base.py, retrieval_only.py, factory.py | — | TC-AI-08…11 | abstains without evidence; cites passages | PARTIALLY_COMPLETED |
| User registration & login (CAP-09) | identity, applicant, notification | apps/api/src/main/java/in/tribaleduai/api/identity/**, applicant/**; apps/web/src/components/auth/* | `/api/v1/auth/*`, `/api/v1/me`, `/api/v1/me/profile`, `/api/v1/admin/users`; tables users, roles, user_roles, email_otps, applicant_profiles | TC-AUTH-01…11, TC-RBAC-01…08, TC-PROF-01…04, E2E-08…16 | registration → OTP → login → profile works end to end in UI; officer creation by admin | TESTING |
| Scholarship application (CAP-10) | application | — | — | — | — | PLANNED |
| OCR verification (CAP-17) | ai-service | contracts.py (contract only) | — | — | — | PARTIALLY_COMPLETED |
| Eligibility check (CAP-16) | eligibility | — | — | — | — | PLANNED |
| Officer verification (CAP-12) | workflow | — | — | — | — | PLANNED |
| Admin analytics (CAP-13) | reporting | — | — | — | — | PLANNED |
| Fraud/duplicate detection (CAP-18) | integrity | — | — | — | — | NOT_STARTED |
| AI chatbot (CAP-19) | knowledge + ai-service | see above | — | — | — | PARTIALLY_COMPLETED |
