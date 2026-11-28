# PROJECT-CONTEXT.md — TribalEduAI (SIH 2026 · SIH26239)

> Living context file. Read this first in every working session.
> Last updated: 2026-11-28 · Phase 1 (Foundation) complete · Next: Phase 2 after Conflicts 1–6 are approved.

## 1. Sources of truth (in priority order)

1. **TribalEduAI Implementation-Ready Technical Report v1.0** (dated 2026-11-28) — primary technical spec.
   It was provided as a PDF (`TribalEduAI_Implementation_Ready_Report.pdf`), not the `.docx` the master prompt mentions.
   Store a copy at `docs/reference/TribalEduAI_Implementation_Ready_Report.pdf` (pending: the user adds the file; OD-P01).
   Section references below use the report numbering, for example "R§6.5" for report section 6.5.
2. **Master prompt** (product vision, extra roles and modules). Where it conflicts with the report, the conflict is logged in
   `DECISIONS.md` §C and is **not** resolved silently.
3. **Official government guidelines**, which are the only valid source for real scheme rules. Neither the report nor the prompt is a policy source.

## 2. What TribalEduAI is

One configurable, auditable platform that runs the whole lifecycle of Scheduled Tribe (ST) scholarships and fellowships:

discovery → profile → application → document upload → AI document pre-processing → deterministic eligibility →
multi-level human scrutiny → deficiency/resubmission → selection → authorised decision → notification →
award/fellowship tracking → grievances → audit and analytics.

**The core principle (R§1.1, R§5.1):** AI only assists. It classifies, extracts, flags and retrieves. It never approves,
rejects, ranks, awards or authenticates. Every official outcome comes from an authorised human, with a reason code,
an explanation and an audit event.

## 3. Problems it solves (R§1.2)

| Today | TribalEduAI |
|---|---|
| Information spread across several portals | One versioned scheme catalogue that cites its official sources |
| Manual reading of certificates | OCR plus extraction, with confidence scores and evidence regions; officers confirm or correct |
| Opaque, inconsistent eligibility checks | A deterministic rule DSL with PASS / FAIL / NEEDS_REVIEW and an explanation for each rule, replayable |
| Applicants can't see progress | An applicant timeline in plain language with one clear next action |
| Deficiency letters by post or email | A structured deficiency → response loop with a due date, where earlier versions are kept |
| Weak traceability | An append-only audit log, workflow events and pinned scheme versions |
| Questions go to helpdesks | A RAG assistant that answers only from approved documents and abstains otherwise |

## 4. Users

| Persona (prompt) | Report role | Scope attribute |
|---|---|---|
| Applicant / student | Applicant | own records only |
| Institute verification officer | Institution verifier | institution_id |
| District officer | *(not in report: added)* | district_id |
| State officer | *(not in report: added)* | state_id |
| Scrutiny officer (ministry level) | Scrutiny officer | scheme_id |
| Selection committee | Selection committee member | scheme_id |
| Approving authority | Approving authority | scheme_id |
| Ministry administrator | Scheme administrator (+ reporting) | ministry, see DECISIONS OD-P05 |
| Fellowship administrator | *(implicit in report's fellowship module)* | scheme_id |
| Grievance officer | Helpdesk / grievance officer | scheme_id or state_id |
| Auditor | Auditor (read-only; not in prompt: kept from report) | global, read |
| Super administrator | System administrator (no policy or decision authority) | platform |

## 5. Where data comes from (prompt §6, R§1.7, R§8.6)

| Source | Examples | Trust level | How it enters |
|---|---|---|---|
| Official government publications | Guideline PDFs, notices, FAQs (tribal.nic.in, dbttribal, NSP, NOS portal) | Authoritative, **after** a human approves it | An admin downloads it by hand and uploads it, recording source URL, checksum and dates. No aggressive scraping. |
| Admin-authored configuration | Scheme versions, form schema, document checklist, rule set, workflow stages | Policy, once dual-approved and published | Admin UI: DRAFT → VALIDATION → REVIEW → APPROVAL → PUBLISHED (R§6.9) |
| Applicant-entered | Profile, form data, declared income, bank reference | Unverified (R§6.4) | Applicant portal; the original value is kept and changes are versioned |
| OCR / AI-extracted | Income amount, marks, certificate number | Provisional, with confidence and evidence | AI worker → `document_ai_results` |
| Human-reviewed | Officer-confirmed fields | Reviewed evidence | `document_review_values` (separate from the raw OCR) |
| Institution-entered | Enrolment, course, admission | Verified within the institution's scope | Institution verifier accounts. Manual in the MVP. |
| External issuers (DigiLocker, NSP, DBT) | — | **Not available.** Adapters are mocked and labelled DEMO (R§8.6) | Adapter interface plus feature flag only |
| Synthetic demo data | Applicants, documents, grievances, fellowships | Labelled DEMO | Seed scripts plus a demo reset |

## 6. How data moves between modules

```
Applicant UI ──REST──▶ Spring Boot (modular monolith) ──▶ PostgreSQL (source of truth)
                                   │  same TX: business row + jobs (outbox) row
                                   ▼
                             job dispatcher ──REST──▶ FastAPI AI service
                                                                 │ fetch from quarantine (S3/RustFS)
                                                                 │ scan → preprocess → classify → OCR → extract → flags
                                   ◀── result callback (service auth) ┘
             persists document_ai_results (machine output; NEVER touches application.status)
                                   │
           Officer UI shows a review task → officer confirms or corrects → document_review_values + audit
                                   │
           Eligibility engine: verified facts + pinned rule set → eligibility_evaluations (replayable)
                                   │
           Workflow state machine (guarded transitions) → workflow_events + audit_events + notification outbox
```

## 7. How AI is used

1. **Document intelligence** (R§5.2): quarantine, signature/type check, malware scan, preprocessing (deskew, denoise),
   classification, OCR (PaddleOCR, with Tesseract as fallback), field extraction, normalisation, calibrated confidence,
   consistency checks against the applicant's own values, then anomaly flags, which create **review tasks only**.
2. **Scholarship assistant (RAG)** (R§5.7–5.8): only approved guideline documents are chunked and embedded into pgvector.
   Retrieval is filtered by scheme, year and language. Answers cite title, year and page/section, and the assistant
   abstains if evidence is insufficient. It never decides eligibility, and no PII goes into prompts.
3. **Not AI:** eligibility (a deterministic DSL), the workflow, decisions, merit ranking and authenticity checks.

## 8. How officers interact with an application

The officer queue is scoped by role and jurisdiction. An officer opens a case and sees:
- the original document beside the machine-extracted values (labelled as machine), with confidence and the evidence box;
- the applicant-declared value and any mismatch flags;
- the eligibility result for each rule and the pinned rule version.

From there the officer can confirm or correct fields, **raise a deficiency**, **forward** the case to the next configured
stage, or **recommend** an outcome. Committee members record their assessments. Only the approving authority records
APPROVED, REJECTED or WAITLISTED. Every one of these actions is a guarded transition with a reason, an audit event and an optimistic-lock check.

## 9. Lifecycle (canonical: R Appendix A, extended for multi-level scrutiny)

```
DRAFT → SUBMITTED → INITIAL_VALIDATION → UNDER_SCRUTINY[stage: INSTITUTE → DISTRICT → STATE → MINISTRY]*
   ⇄ DEFICIENCY_RAISED → RESUBMITTED → UNDER_SCRUTINY (same stage)
→ ELIGIBILITY_VERIFIED → READY_FOR_SELECTION → UNDER_SELECTION
→ PROVISIONALLY_SELECTED | WAITLISTED | REJECTED(authority only)
→ APPROVED → AWARDED → ACTIVE → COMPLETED
* the stages are configured per scheme version; not every scheme uses every level.
```

## 10. Non-negotiable guardrails

- No invented policy values, APIs, credentials or integrations. All demo values are labelled DEMO.
- Published scheme or rule versions are immutable, and each application is bound to one `scheme_version_id`.
- Missing or uncertain facts give NEEDS_REVIEW. They never silently pass or fail.
- Server-side authorisation is checked on every object, with automated tests against cross-user access (IDOR).
- Documents are stored privately and served only through short-lived signed URLs issued after an authorisation check.
- No raw Aadhaar storage. Bank account numbers are masked when displayed (see OD-P04).
- No real personal data in local, dev or demo environments.

## 11. Local environment (observed 2026-11-28)

- macOS (darwin). JDK 21.0.7 (Temurin) and 17 are installed; the build uses 21. Node 25.7 locally (the Docker images use Node 24 LTS), Python 3.14 locally
  (the AI service runs only in the Python 3.11 container). Docker Desktop has 8 GB.
- Another local project (`engineerhub`) uses ports 5440, 6380, 8025, 8081, 9000 and 9001, and a host Postgres uses 5432, so TribalEduAI uses its own ports (D-034).
- Repository: https://github.com/Ajayrazz/TribalEduAI-SIH26239 (provided by the user).

## 12. Working agreements

- Work is phase-gated: present a plan, get approval, then implement.
- Update `TASK-TRACKER.md` after each meaningful task. Log architecture, policy and security choices in `DECISIONS.md`.
- Ask the user before any decision that affects architecture, policy, security or business behaviour.
