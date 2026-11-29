# Software Requirements Specification: TribalEduAI

| | |
|---|---|
| Version | 0.1 (draft), 2026-11-28 |
| Project | TribalEduAI: AI-Enabled Scholarship and Fellowship Management System for Scheduled Tribes |
| Problem statement | Smart India Hackathon 2026, SIH26239 (Ministry of Tribal Affairs) |
| Institution | Lovely Professional University: B.Tech Computer Science and Engineering (capstone) |
| Structure | Adapted from IEEE Std 830-1998 / ISO/IEC/IEEE 29148 headings |
| Status column | ✅ implemented and tested · 🟡 partial · 📐 specified, not implemented |

This SRS consolidates [docs/REQUIREMENTS-SPECIFICATION.md](../REQUIREMENTS-SPECIFICATION.md) (from the Implementation-Ready Report §2),
[03-stakeholder-requirements.md](03-stakeholder-requirements.md) and the official scheme rules in [docs/policy-sources](../policy-sources).
It records only what is actually implemented as implemented.

## 1. Introduction
### 1.1 Purpose
This document specifies a single, configurable, auditable platform for administering Ministry of Tribal Affairs scholarship and fellowship schemes,
from application to post-award management, with AI-assisted (never AI-decided) verification.
### 1.2 Scope
**In scope:**
- applicant accounts and profiles
- scheme catalogue with versioned configuration
- dynamic applications and document upload
- OCR-assisted review
- deterministic eligibility
- multi-level scrutiny with a defect loop
- selection support and authorised decisions
- fellowship continuation
- notifications, grievances, dashboards
- an integrity (duplicate and anomaly) module
- a grounded RAG assistant

**Out of scope:** real fund disbursement; replacing NSP or State portals; Aadhaar, DigiLocker, NSP or PFMS integration without authorisation (adapters with mocks only); autonomous AI decisions.
### 1.3 Definitions
PMS: Post-Matric Scholarship for ST students · NFST: National Fellowship for Higher Education of ST Students · INO: Institute Nodal Officer · DSL: domain-specific language (eligibility rules) ·
RAG: retrieval-augmented generation · OCR: optical character recognition · DEMO: synthetic data or configuration not verified by a policy owner.
### 1.4 References
Implementation-Ready Technical Report v1.0 (R); SIH26239 statement; SRC-001…SRC-008 (docs/policy-sources/SOURCE-REGISTER.md); literature R1–R19 (02-literature-review.md).

## 2. Overall description
### 2.1 Problem statement
MoTA schemes are processed through separate portals with manual, repeated verification, which causes delays, limited visibility and verification errors
(01-portal-study §5). The statement asks for one configurable, AI-assisted platform with human oversight, tracking and dashboards.
### 2.2 Objectives
O1: one platform, schemes as configuration · O2: explainable, reproducible eligibility from cited guidelines · O3: less manual document checking through assistive OCR ·
O4: transparent multi-level workflow with deficiency handling · O5: transparent merit support for committees · O6: tracking for applicants and dashboards for MoTA ·
O7: integrity flags for duplicates and anomalies · O8: grounded multilingual assistance · O9: security, privacy, accessibility.
### 2.3 Product perspective
A web application (Next.js), a core API (Spring Boot modular monolith), an AI service (FastAPI), PostgreSQL + pgvector, Redis and S3-compatible storage, deployed with Docker Compose
(docs/SYSTEM-ARCHITECTURE.md; docs/diagrams/component.md).
### 2.4 User classes
Twelve stakeholder roles, S1–S12 (03-stakeholder-requirements §1). The role model is pending approval (Conflicts 1–2).
### 2.5 Constraints
C1 official guidelines are the only policy source; unverifiable values are NEEDS_VERIFICATION · C2 no real personal data outside an authorised deployment ·
C3 no unauthorised government integrations · C4 Aadhaar not stored (R§4.1) despite scheme requirements (C-10) · C5 Java 21, Python 3.11, Docker Compose deployability ·
C6 Gemini as the first LLM, behind a provider interface · C7 GIGW 3.0 / WCAG 2.1 AA · C8 DPDP Act 2023 applicability to be confirmed by counsel.
### 2.6 Assumptions and dependencies
A1 demo data is synthetic · A2 one synthetic State for PMS fee values · A3 email delivery is captured locally (Mailpit) until a provider is configured · A4 the official guidelines collected on 2026-11-28 are current, pending review.

## 3. Functional requirements
| ID | Requirement | Source | Pri | Status |
|---|---|---|---|---|
| FR-AUTH-01 | Email registration; secure login (Argon2id); email OTP verification (hashed OTP, expiry, resend limit, single use, rate limit) | R FR-AUTH-01; team decision | P0 | ✅ (Phase 2) |
| FR-AUTH-02 | RBAC plus scope (institution/district/State/scheme/assignment); 404 on deny; denials audited | R FR-AUTH-02 | P0 | ✅ roles + scope + SoD + audit; per-object checks on applications arrive with Phase 4/7 |
| FR-AUTH-03 | TOTP MFA for privileged roles | R | P1 | 📐 |
| FR-AUTH-04 | Server-side sessions; logout and disable revoke sessions | R | P0 | ✅ |
| FR-AUTH-05 | SMS OTP through a provider-independent interface; DEMO stub only | team decision | P2 | 🟡 interface + DEMO stub |
| FR-PROF-01 | Profile with completeness; changes versioned; sensitive fields encrypted and masked | R | P0 | ✅ |
| FR-SCH-01 | Catalogue of published scheme versions with year, dates, source and eligibility summary | R | P0 | ✅ (Phase 3) |
| FR-SCH-02 | Version lifecycle with dual approval; immutable once published; source citation per rule | R, D-028 | P0 | ✅ (Phase 3; D-049…D-052) |
| FR-SCH-03 | Configurable scrutiny stages per scheme (PMS: institute → district → state; NFST: university → ministry) | SRC-001 §5, SRC-002 §3.4 | P0 | 🟡 stages configured and validated per version (D-053); routing applications through them arrives with Phase 7 |
| FR-APP-01..03 | Drafts, validation, idempotent submission, reference number, receipt, snapshot pinned to the scheme version | R | P0 | 📐 |
| FR-DOC-01..02 | Allowed types and limits, magic-byte check, quarantine, malware scan, versioning | R | P0 | 🟡 private storage ✅ |
| FR-AI-01 | OCR + classification + extraction with confidence, evidence box and model version | R §5 | P0 | 🟡 contract and async path ✅ |
| FR-AI-02 | Anomalies create review tasks, never decisions | R | P0 | 🟡 structural guarantee ✅ |
| FR-ELG-01..02 | Deterministic three-valued evaluation; PASS/FAIL/NEEDS_REVIEW; NEEDS_VERIFICATION rules can never FAIL; replay | R §6, D-028 | P0 | 📐 |
| FR-ELG-03 | Preliminary self-check and scheme recommendation (deterministic + cited LLM explanation) | CAP-16 | P1 | 📐 |
| FR-WF-01 | Defect/deficiency loop with reason, due date, response and history | R, SRC-001 §5.1 | P0 | 📐 |
| FR-WF-02 | Committee assessment; authorised decision with reason code, explanation and confirmation | R, SRC-002 §3.6–3.7 | P0 | 📐 |
| FR-WF-03 | Legal state transitions only; invalid ones rejected and audited | R App. A | P0 | 📐 |
| FR-SEL-01 | Merit score decision support (e.g. NFST: 50% NET + 50% PG), with category slot simulation | SRC-004, SRC-002 §2.5 | P1 | 📐 |
| FR-FEL-01 | Award, joining, quarterly continuation, annual progress, completion, status-only payment ledger | SRC-002 §3.8–4.3 | P1 | 📐 |
| FR-INT-01 | Integrity flags: duplicate submissions, repeated document hashes, certificate-number collisions, conflicting identity fields; human review. **No bank-account comparison** without approval. | CAP-18; team decision | P1 | 📐 |
| FR-NOT-01 | In-app and email notifications from an outbox with retries; SMS stub | R | P1 | 📐 |
| FR-GRV-01 | Grievance lifecycle (OPEN → … → CLOSED) with escalation | prompt §13 | P1 | 📐 |
| FR-REP-01 | Role-scoped dashboards and downloadable reports; minimum aggregation thresholds | R | P1 | 📐 |
| FR-RAG-01 | Assistant answers only from approved documents, with citations; abstains otherwise; Gemini via provider interface; retrieval-only fallback | R §5.7–5.8 | P1 | 🟡 interface + fallback ✅ |
| FR-AUD-01 | Append-only, tamper-evident audit log for critical actions | R | P0 | ✅ |
| FR-PLT-01 | Async job outbox to the AI service with retries, dead-letter and idempotent callbacks | D-013r | P0 | ✅ |

## 4. External interface requirements
| Interface | Specification | Status |
|---|---|---|
| User interface | Responsive web, EN/HI, WCAG 2.1 AA target, role-specific navigation (docs/UI-UX-SPECIFICATION.md) | 🟡 shell + status page |
| Core REST API | `/api/v1`, JSON envelopes, OpenAPI contract docs/api/openapi.json | 🟡 system endpoints |
| AI service API | `POST /v1/jobs` (202) + callback; docs/api/ai-service.openapi.json | ✅ |
| LLM | Gemini API through `LlmProvider` (server-side key) | 📐 adapter |
| Email | SMTP (Mailpit locally) | 📐 |
| SMS | Provider-independent interface; DEMO stub | 📐 |
| Government systems (Aadhaar, DigiLocker, NSP, PFMS, DBT) | Not integrated; adapter interfaces with clearly labelled mocks only | 📐 |

## 5. Non-functional requirements
| ID | Requirement | Status |
|---|---|---|
| NFR-SEC-01 | TLS (deployment); secure headers; CSRF; least privilege; secrets in env/secret store; dependency and secret scanning | 🟡 |
| NFR-SEC-02 | Data minimisation; no raw Aadhaar; bank details masked; retention per approved schedule; PII-free logs | 📐 |
| NFR-PERF-01 | p95 < 2.5 s for normal read APIs under agreed load; uploads and AI asynchronous | 🟡 async ✅; load test 📐 |
| NFR-REL-01 | Idempotent commands; retry-safe jobs; backups with restore drill | 🟡 |
| NFR-OBS-01 | Correlation IDs across web → API → AI; metrics and alerts | 🟡 trace IDs ✅ |
| NFR-ACC-01 | GIGW 3.0 / WCAG 2.1 AA; automated axe checks; manual screen-reader pass | 🟡 axe 0 violations on existing pages |
| NFR-I18N-01 | EN/HI; extensible to other languages; no tribal language claimed until implemented | 🟡 |
| NFR-MAINT-01 | Enforced module boundaries; migrations; tests in CI | ✅ |
| NFR-PORT-01 | Docker Compose; environment configuration; provider-independent deployment | ✅ local; 📐 VM |

## 6. Security requirements (summary; details in docs/SECURITY-AND-PRIVACY.md)
Server-side authorisation on every object · separation of duties (system admin ≠ policy approver ≠ decision authority) · hashed OTPs and passwords · encrypted sensitive fields ·
private document storage with short-lived signed URLs · quarantine and scanning · tamper-evident audit · prompt-injection-resistant assistant · no PII in prompts or logs.

## 7. Use cases
Diagram: [docs/diagrams/use-case.md](../diagrams/use-case.md).
| UC | Name | Primary actor | Precondition | Main flow | Postcondition |
|---|---|---|---|---|---|
| UC-01 | Register and verify email | Applicant | — | enter email/password → receive OTP → enter OTP | account verified |
| UC-02 | Discover scheme and check eligibility | Applicant | verified | browse → open scheme → preliminary check | rule-by-rule result shown (informational) |
| UC-03 | Apply with documents | Applicant | published scheme, open window | draft → upload → review extracted values → submit | application SUBMITTED, pinned to version, receipt |
| UC-04 | Verify application | Institute/District/State/Ministry officer | assigned, in scope | open → review docs and flags → verify / defective / reject | stage advanced or deficiency raised; audited |
| UC-05 | Respond to deficiency | Applicant | DEFICIENCY_RAISED | read reason → upload correction | RESUBMITTED; history kept |
| UC-06 | Committee assessment | Committee member | READY_FOR_SELECTION | review merit support → record assessment | assessment stored |
| UC-07 | Record official decision | Approving authority | assessments complete | choose outcome → reason → confirm | APPROVED/REJECTED/WAITLISTED; applicant notified |
| UC-08 | Publish scheme version | Scheme admin (+ second approver) | draft validated | submit review → approve → publish | immutable version live |
| UC-09 | Fellowship continuation | University / fellowship admin | award active | upload quarterly certificate → approve | continuation recorded |
| UC-10 | Raise grievance | Applicant | logged in | submit → track | resolved/closed |
| UC-11 | Ask assistant | Applicant | — | ask → cited answer or abstention | — |
| UC-12 | Review integrity flag | Officer | flag raised | inspect evidence → disposition | flag closed; audited |

## 8. Acceptance criteria
The acceptance scenarios of the report (R§2.5) apply, plus:
AC-1 an application stays bound to its scheme version after a new version is published ·
AC-2 a missing fact yields NEEDS_REVIEW, never FAIL ·
AC-3 a NEEDS_VERIFICATION rule never yields FAIL ·
AC-4 an officer cannot see out-of-scope applications (IDOR tests) ·
AC-5 only the approving authority can record final approval ·
AC-6 OCR or integrity flags never change application status ·
AC-7 the assistant abstains when no approved source supports the answer ·
AC-8 every critical action produces a verifiable audit event ·
AC-9 a duplicate submission returns the original result.
Each AC is turned into an automated test in the phase that implements it (TESTING-AND-DEFECT-REGISTER.md).

## 9. Traceability
Requirement → module → files → tests → evidence: [CAPSTONE-PROJECT-TRACKER.md](../../CAPSTONE-PROJECT-TRACKER.md#traceability-matrix-requirement--implementation--evidence).
