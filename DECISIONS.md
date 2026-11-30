# DECISIONS.md — TribalEduAI

Statuses: **ACCEPTED (report)** = the report already decides it · **PROPOSED** = my recommendation, awaiting approval ·
**OPEN** = needs the user's or a policy owner's decision · **DEFERRED** = outside the prototype's scope.

## A. Decisions already taken by the report

| ID | Decision | Source |
|---|---|---|
| D-001 | Modular monolith (Spring Boot) plus an isolated Python FastAPI AI service. No microservices. | R§3.1 |
| D-002 | PostgreSQL is the source of truth; pgvector for retrieval; Redis for cache and rate limits | R§3.3 |
| D-003 | Eligibility uses a constrained JSON DSL with three-valued logic (PASS/FAIL/NEEDS_REVIEW). No eval, scripts or SQL. | R§6.3, 6.7 |
| D-004 | Published scheme and rule versions are immutable; each application is pinned to its `scheme_version_id` | R§2.4, 6.9 |
| D-005 | AI output is evidence only and can never change decision state | R§3.10, 5.1 |
| D-006 | Transactional outbox, idempotent consumers, optimistic locking | R§3.7 |
| D-007 | Private object storage plus short-lived signed URLs; quarantine before scanning | R§3.7, 8.7 |
| D-008 | DigiLocker, NSP, DBT, Aadhaar and payment integrations are adapters with mocks, labelled DEMO | R§1.4, 8.6 |
| D-009 | Payments are a status ledger only, with no disbursement | R§2.4 |
| D-010 | Accessibility target is GIGW 3.0 and WCAG 2.1 AA | R§2.3, 8.9 |

## B. Proposed engineering decisions (I recommend these; approve or change)

| ID | Proposal | Rationale |
|---|---|---|
| D-011 | Use the **report's table names** (schemes, eligibility_rule_sets, document_ai_results, workflow_events, audit_events, guideline_documents/chunks) and **add** the prompt's extra entities (states, districts, institutions, permissions, application_snapshots, verification_records, committee_assessments, progress_reports). The mapping is documented in docs/DATABASE-DESIGN.md. | The prompt says to "follow the DB design in the DOCX"; its own list uses different names for the same concepts |
| D-012 | Multi-level scrutiny is modelled as **stages inside `UNDER_SCRUTINY`** (`applications.current_stage`), with a per-scheme `workflow.stages` list (e.g. INSTITUTE → DISTRICT → STATE → MINISTRY). Moving between stages is a workflow_event, and a deficiency returns the case to the stage that raised it. | Keeps the Appendix A state machine canonical while supporting the prompt's multi-level chain. The report's `current_stage` column already exists. |
| D-013 | Queue: **RabbitMQ** with DLQ, fed by a Postgres outbox relay | R§3.3 names RabbitMQ; the prompt defers to the report |
| D-014 | Auth: Spring Security, **server-side sessions in Redis** (Spring Session), HttpOnly cookies, CSRF, Argon2id. Next.js calls the API through a same-origin rewrite. Email OTP verification in the MVP; phone/SMS later via an adapter. | Revocation is trivial (FR-AUTH-04) and no tokens are kept in browser storage. Avoids running Keycloak for a hackathon. |
| D-015 | Object storage: **MinIO** locally (S3 API), so any S3-compatible store can replace it | R§3.3 |
| D-016 | Malware scanning: **ClamAV** container under an optional compose profile. When it is off, files remain `SCAN_SKIPPED_DEV` and are clearly marked. | ClamAV needs about 1–1.5 GB of RAM, which can be heavy on a laptop |
| D-017 | AI service runs in a **Python 3.11 Docker image** (the host has 3.14, which PaddleOCR doesn't support yet) | Observed environment |
| D-018 | Embeddings: a self-hosted multilingual model (for example multilingual-e5 or bge-m3, chosen after a small EN/HI benchmark) | No PII leaves the system; supports Hindi |
| D-019 | Eligibility evaluations have `kind = PRELIMINARY` (applicant self-check, from declared data, always marked "informational") or `OFFICIAL` (at submit or re-run from verified facts) | The prompt's pre-application check vs the report's snapshot-based engine |
| D-020 | Frontend: Next.js App Router, TS strict, Tailwind, shadcn/ui, React Hook Form + Zod, Recharts, next-intl (en/hi). Forms are rendered from `form_schemas` JSON. | Prompt §17 / R§3.3 |
| D-021 | Testing: JUnit 5 + Testcontainers, ArchUnit for module boundaries, Vitest + Testing Library, Playwright for E2E, pytest, and axe-core accessibility checks | R§10.5 |
| D-022 | Local email goes to **Mailpit**; in-app notifications come first | Prompt §12 |
| D-023 | Audit table is append-only through an INSERT-only DB role plus a per-row hash chain (`prev_hash`) | R§8.8 tamper-evidence |

## C. Inconsistencies found (report vs prompt) — need your call

| ID | Conflict | Proposed resolution |
|---|---|---|
| C-01 | The prompt refers to a **.docx**; the report was supplied as a **PDF** | Treat the PDF as the same spec. Keep a copy at `docs/reference/`. |
| C-02 | **Roles:** the prompt adds District, State, Fellowship-admin and Super-admin roles and drops **Auditor** and **Approving authority** as separate roles | Use the union (12 roles in PROJECT-CONTEXT §4). Keep Auditor and Approving authority. |
| C-03 | **The "Ministry Administrator"** (prompt) manages users, schemes and escalated cases. The report requires separating system admin, policy approval and decisions (R§8.3). | Split it into SCHEME_ADMIN (+ reporting) and SYSTEM_ADMIN. A single person can hold both in the demo, but not decision authority. → OD-P05 |
| C-04 | **Bank details:** the prompt asks applicants to add bank account details. The report says to avoid storing full account data unless authorised and to keep a masked reference (R§5.3). | Store the full number encrypted (AES-GCM), show it masked (XXXX1234), and give access only to fellowship admins. Or store last 4 digits + IFSC only. → OD-P04 |
| C-05 | **Real scheme rules:** the prompt wants "manually reviewed rules derived from public guidelines". The report forbids copying thresholds without policy-owner confirmation (R§1.7). | Seed demo schemes whose values are transcribed from public guidelines, tagged `DEMO — transcribed from <URL, date>, not policy-owner verified`. Or use plainly synthetic values. → OD-P03 |
| C-06 | **Paths to REJECTED:** Appendix A only allows REJECTED from UNDER_SELECTION. An eligibility FAIL during scrutiny would then have no exit. | Allow APPROVING_AUTHORITY to reject from UNDER_SCRUTINY and ELIGIBILITY_VERIFIED too, with a reason code. Add WITHDRAWN for the applicant (from DRAFT through UNDER_SCRUTINY). → OD-P06 |
| C-07 | **Deficiency deadline missed:** neither document defines what happens | Make it configurable per scheme: auto-escalate to an officer (default) with no automatic rejection |
| C-08 | The prompt's **Fellowship admin "records disbursement information"** | Treat it as a status ledger only (D-009), with an external reference stored as a hash |
| C-09 | **Grievance statuses** come only from the prompt (7 states) | Adopt them. The report has no grievance state machine. |

## C2. Conflicts 1–6: final approval table (2026-11-28, updated with official-guideline evidence)

Numbering is the one shown to the user. Mapping: 1=C-02, 2=C-03, 3=C-04/OD-P04, 4=C-05/D-028, 5=D-012, 6=C-06+C-07.
**APPROVED individually by the user on 2026-11-28: all six as recommended, plus C-10 (declaration only) and C-11 (Post-Matric first, then NFST).** Each is now an ACCEPTED decision.

| # | Original conflict | Evidence from official guidelines (new) | Recommended final decision | Technical impact |
|---|---|---|---|---|
| 1 | Roles: prompt adds District/State/Fellowship/Super-admin; report has Auditor and Approving authority | PMS names Institute Nodal Officer and District/State Nodal Officers (SRC-001 §5.1–5.2). NFST names the University nodal officer, Ministry verification and a Selection Committee (SRC-002 §3.4–3.6). | **12 scoped roles**: APPLICANT, INSTITUTION_VERIFIER, DISTRICT_OFFICER, STATE_OFFICER, MINISTRY_SCRUTINY_OFFICER, SELECTION_COMMITTEE_MEMBER, APPROVING_AUTHORITY, SCHEME_ADMIN, FELLOWSHIP_ADMIN, GRIEVANCE_OFFICER, AUDITOR, SYSTEM_ADMIN | `roles` seed data; `user_roles(scope_type, scope_id)`; policy service checks role + scope + stage; IDOR test matrix per role |
| 2 | "Ministry Administrator" does users + schemes + escalations vs report's separation of duties (R§8.3) | NFST: "Decision of the Ministry … final" comes through a Selection Committee (SRC-002 §3.6–3.7), separate from portal administration | **Split** into SCHEME_ADMIN (configure, publish with a second approver, dashboards) and SYSTEM_ADMIN (users, roles). Neither can decide applications; APPROVING_AUTHORITY is separate. | Separate permission sets; publish needs two distinct SCHEME_ADMIN users; demo accounts per role |
| 3 | Bank details: prompt collects them; report says avoid storing full numbers | Both schemes pay by DBT to an Aadhaar-linked account (SRC-001 §3.2(d); SRC-002 §4.1). **TribalEduAI does not pay** (D-009). The team deferred bank matching (2026-11-28). | **Store only IFSC + last 4 digits + "account holder is applicant" declaration**; never the full number | No bank-encryption key management; `applicant_profiles.bank_ifsc`, `bank_last4`; a real DBT export would later need a new, authorised field (migration) |
| 4 | Scheme rules: prompt wants official rules; report forbids copying without policy-owner confirmation | Rules now transcribed with page references (POST-MATRIC-ST.md, NFST.md). Some values are genuinely unverifiable: State fee amounts, current HRA %, NET vs NET-JRF. | **D-028**: per-rule source + `VERIFIED_FROM_SOURCE / NEEDS_VERIFICATION`; NEEDS_VERIFICATION rules can never FAIL; null thresholds stay null; second-person review; scheme labelled DEMO | Rule DSL gains `source{}` and `verification` fields; evaluator downgrades FAIL→NEEDS_REVIEW for unverified rules; tests for that path |
| 5 | Multi-level scrutiny vs report's single UNDER_SCRUTINY state | **Chains differ by scheme**: PMS institute → district/state (SRC-001 §5); NFST university → ministry (SRC-002 §3.4) | **Stages inside UNDER_SCRUTINY**, configured per scheme version (`workflow.stages[]`); deficiency returns to the raising stage | `applications.current_stage`; `verification_records` per stage; stage config in `scheme_versions.config_json`; no code change to add a scheme |
| 6 | Report allows REJECTED only from UNDER_SELECTION by the approving authority; no withdrawal; no deadline rule | **PMS lets nodal officers at every level "verify, reject or mark defective", with reasons shown to the student** (SRC-001 §5.1(d), §5.2(ii)). NFST: Ministry marks defective; the committee and Ministry decide (SRC-002 §3.4, §3.7). | **(a)** Stage officers may reject **only if the scheme's stage config sets `canReject`** (PMS: yes; NFST: no, Ministry/committee only), always with a reason code and explanation, shown to the applicant with the grievance path. **(b)** Add WITHDRAWN (applicant, before selection). **(c)** A missed deficiency deadline escalates to an officer and never auto-rejects. | State machine: REJECTED reachable from UNDER_SCRUTINY, guarded by stage permission; decision record + audit; applicant timeline shows the reason; tests per scheme config |

### New items from the research (also need the user's decision)
| ID | Issue | Evidence | Recommendation |
|---|---|---|---|
| C-10 | **[ACCEPTED: declaration only]** **Aadhaar is mandatory in both schemes**, but the report says never store Aadhaar without lawful authorisation (R§4.1, R§8.6) | PMS: Aadhaar number in documents; Aadhaar-linked bank account (SRC-001 §3.2(d), §6(a)). NFST: Aadhaar mandatory under a Section 7 notification; DigiLocker uploads (SRC-002 §3.2). | Do **not** collect Aadhaar numbers. Record a declaration only. Rules PMS-R04 and NFST-R09 are always NEEDS_REVIEW ("verified outside TribalEduAI through the authorised channel"). State this limitation openly in the demo and report. |
| C-11 | **[ACCEPTED: Post-Matric M2, NFST immediately after]** **Scope emphasis:** SIH26239 names NFST and NOS (MoTA-run Central Sector Schemes) as examples; Post-Matric is State-run, with MoTA only monitoring | sih.gov.in PS text; SRC-001 §5.3; dbttribal scheme list | Keep the approved M2 (Post-Matric) **or** make NFST the first workflow. If M2 stays Post-Matric, start NFST (selection committee + fellowship lifecycle) right after it, because evaluators will look for it. |

## D. Open decisions (status after review round 1, 2026-11-28)

| ID | Question | Status |
|---|---|---|
| OD-P01 | Report PDF in `docs/reference/` | OPEN: user to drop the file in |
| OD-P02 | LLM provider | **ACCEPTED 2026-11-28: Google Gemini first**, behind the swappable `LlmProvider` interface (D-030, ADR 0003) |
| OD-P03 | Pilot schemes | **ACCEPTED**: Post-Matric Scholarship for ST students and NFST, built from official MoTA guidelines. Values that can't be verified are marked NEEDS_VERIFICATION (see D-028). |
| OD-P04 | Bank storage | **ACCEPTED**: IFSC + last 4 digits + holder declaration only (Conflict 3) |
| OD-P05 | Ministry Administrator split | **ACCEPTED**: SCHEME_ADMIN / SYSTEM_ADMIN split; only APPROVING_AUTHORITY decides (Conflict 2) |
| OD-P06 | Extra workflow states | **ACCEPTED**: config-gated stage rejection, WITHDRAWN, deadline escalation (Conflict 6) |
| OD-P07 | Languages EN and HI | PROPOSED (no objection raised) |
| OD-P08 | Team | **ACCEPTED**: a team project. Module ownership, API contracts first, branches and PRs. |
| OD-P09 | Deadline | Not confirmed. Plan uses relative milestones (MASTER-PLAN §9). |
| OD-P10 | GitHub | **ACCEPTED**: repo, protected `main`, PRs, Issues/Projects, Actions |
| OD-P11 | ClamAV | PROPOSED: optional profile, switched on for the demo |
| OD-P12 | Java | **ACCEPTED**: Java 21 LTS, **Maven**; Spring Boot **4.2.0** (see D-025r) |

## D2. Open decisions raised by the capstone audit (2026-11-28)

| ID | Question | Recommendation |
|---|---|---|
| OD-P13 | Cloud target for CAP-22 (deployment) | A single VM on a free/student tier (e.g. a credit-funded instance running Docker Compose behind HTTPS) for the demo; production hosting stays a policy-owner decision (OD-05) |
| OD-P14 | Academic details for the Black Book: institution, department, guide name, team members, college certificate/declaration format | Provided by the student; templates only until then |
| OD-P15 | Diagram tooling | Mermaid in Markdown (versioned, renders on GitHub, ER generated from the live schema); draw.io only where Mermaid can't express it. No Figma unless designs are actually made. |
| OD-P16 | SMS provider for OTP/notifications | Email OTP first; SMS adapter mocked and labelled DEMO until an authorised provider and credentials exist |
| OD-P17 | May duplicate detection compare bank account references across applicants? | Only hashed/masked references, and only if the team's legal review agrees; otherwise disabled by configuration |
| OD-P18 | Does Fraud/duplicate detection (CAP-18) become a new backend module `integrity`? | Yes: a separate module that consumes document and application events and creates review flags only |

## F. Decisions added in review round 1 (2026-11-28)

| ID | Decision | Status |
|---|---|---|
| D-017 | AI service runs in a Python 3.11 container with pinned dependencies (`requirements.lock` via pip-tools) | ACCEPTED |
| D-024 | The AI service is a separate container that talks to the backend **only through documented REST** (OpenAPI). | ACCEPTED (user) |
| D-013r | **ACCEPTED with the Phase 1 plan (implemented; ADR 0002). Revision of D-013: drop RabbitMQ.** Async work uses a Postgres `jobs` table (outbox, claimed with `FOR UPDATE SKIP LOCKED`, retries with backoff, dead-letter status). The backend's dispatcher sends `POST /v1/jobs` to the AI service (202), and the AI service sends results back to `POST /internal/ai/jobs/{id}/result`. | PROPOSED: simpler, one fewer container, REST-only as requested. The report allows "RabbitMQ or managed queue", and this approach still gives retries, idempotency and DLQ semantics. |
| D-025 | Java 21 + Spring Boot 3.5.x + Maven wrapper; Docker image eclipse-temurin:21 | ACCEPTED |
| D-026 | GitHub: protected `main` (PR + 1 review + green CI), short-lived `feat/<module>-<topic>` branches, conventional commits, CODEOWNERS for each app, PR template with a security/a11y checklist | ACCEPTED |
| D-027 | **Contract-first:** `docs/api/openapi.json` (backend) and `docs/api/ai-service.openapi.json` are written and merged before a module is built in parallel. CI compares the running services with the committed documents (`make contracts`). | ACCEPTED (implemented) |
| D-028 | **NEEDS_VERIFICATION rules:** every rule and parameter carries `source{url, document, page/section, retrievedOn}` and `verification: VERIFIED_FROM_SOURCE / NEEDS_VERIFICATION`. A NEEDS_VERIFICATION rule is still evaluated but **can never produce FAIL**. A false result becomes NEEDS_REVIEW, with the reason "rule not verified against official source". A missing threshold is stored as `null`, never guessed. Publishing requires a second team member's review, and the scheme stays labelled DEMO. | PROPOSED |
| D-029 | Scheme guideline files are fetched **by hand** from tribal.nic.in, the NFST portal and similar sites, checksummed, stored in `docs/policy-sources/` with a source register, then transcribed into rules by a person. No automated scraping. | PROPOSED |

## E. Policy-owner items (from report Appendix D: can't be decided by us; stubbed and labelled in the demo)

OD-01 pilot schemes and years · OD-02 authoritative guideline · OD-03 identity proofing · OD-05 hosting · OD-06 retention ·
OD-07 DigiLocker/NSP/DBT access · OD-08 final approval authority · OD-09 grievance/appeal deadlines · OD-10 payments.
The prototype treats each one as configuration with a clearly labelled demo default.

## G. Decisions made during Phase 1 (2026-11-28)

| ID | Decision | Why |
|---|---|---|
| D-025r | **Spring Boot 4.2.0** (not 3.5.x). Jackson 3, Spring Security 7, Spring Framework 7. | 3.5 is no longer offered by start.spring.io; 4.2.0 is the current stable release and supports Java 21 |
| D-030 | Gemini is the first LLM provider behind `LlmProvider`; `RetrievalOnlyProvider` is the fallback. `GEMINI_MODEL` must be set explicitly (no assumed default). The adapter is built in Phase 9. | User decision (OD-P02); ADR 0003 |
| D-031 | Local object storage is **RustFS 1.0.7** (S3-compatible, Apache-2.0) instead of MinIO; the API creates the bucket at startup | MinIO community images are no longer published; ADR 0004 |
| D-020r | Frontend i18n uses Next.js's **built-in dictionary pattern** (`app/[lang]`, `proxy.ts`), not next-intl | Recommended by the Next 16.4 docs, works with Cache Components, one dependency fewer |
| D-032 | shadcn/ui now generates components using the `cn` npm package (by the shadcn maintainers, repo shadcn-ui/cn) instead of clsx + tailwind-merge; inspected and accepted | Package provenance verified before use |
| D-033 | Flyway versions use **timestamps** (`V<yyyyMMddHHmmss>__<module>_<desc>.sql`) instead of per-module number ranges | Parallel branches can't collide, and out-of-order problems are avoided |
| D-034 | All host ports are configurable in `.env`, with non-default values for Postgres (55432), storage (9010/9011) and Mailpit (8026) | Clashes found on the dev machine; evaluator machines may have the same |
| D-035 | Vitest runs without `@vitejs/plugin-react` (Vite 8 compiles JSX with oxc) | Avoids a Babel 7/8 peer conflict with the shadcn CLI |
| D-036 | The AI service keeps an in-memory, bounded job-ID idempotency guard in Phase 1; the API is the durable idempotency authority. A persistent store comes with the real pipeline in Phase 5. | Simplicity; the API dedupes on `resultId` and re-queues lost jobs |

## H. Decisions made during Phase 2 (2026-11-29)

| ID | Decision | Why |
|---|---|---|
| D-037 | Session cookie policy set explicitly (`TEA_SESSION`, HttpOnly, SameSite=Lax, Secure from `SESSION_COOKIE_SECURE`; true in the prod overlay) via a `CookieSerializer` bean | Boot 4 did not apply `server.servlet.session.cookie.*` to the Spring Session cookie (DEF-012). Asserted by AuthFlowIntegrationTest. |
| D-038 | Spring Session uses the **indexed** Redis repository (`spring.session.data.redis.repository-type=indexed`), so all of a user's sessions can be revoked | FR-AUTH-04: logout everywhere on password reset, disable, role change. The Boot 4 key is `spring.session.data.redis.*` (DEF-013). |
| D-039 | OTP parameters: 6 digits from a CSPRNG; HMAC-SHA256 stored; TTL 10 min (24 h for admin set-up codes); 5 attempts; 60 s resend cooldown; 5 per hour; a new code supersedes older ones; single use | Approved OTP design (2026-11-28), concrete values |
| D-040 | Login hardening: lockout after 5 failures for 15 min; identical responses for unknown email and wrong password, plus a dummy Argon2 check (no timing enumeration); registration of an existing email gives the same response and sends an "account exists" email | OWASP authentication guidance; no user enumeration |
| D-041 | Redis fixed-window rate limits with HMAC-hashed keys (register, login, OTP send/verify, diagnostics); fail open if Redis is down | Abuse protection across replicas without storing emails or IPs in clear |
| D-042 | Role ↔ allowed-scope matrix stored in the `roles` table; SCHEME scope is rejected until schemes exist (Phase 3) | Single source of truth; Conflict 1 |
| D-043 | Separation-of-duties matrix in `Role.conflictsWith` (system admin ⟂ scheme admin/approver/committee/auditor; scheme admin ⟂ approver; approver ⟂ committee; applicant and auditor hold no other role); no self-administration | Conflict 2, R§8.3 |
| D-044 | Officers are created by SYSTEM_ADMIN and activate through an emailed 24 h set-up code (reuses the password-reset flow); the first admin of a non-demo install via `BOOTSTRAP_ADMIN_EMAIL`. No password ever appears in configuration. | No shared or default passwords |
| D-045 | DEMO seed: real State and district names (public geography), **fictional institutions marked "(DEMO)"**, 13 accounts on the reserved `.test` domain; password only in the local `.env` | Synthetic, clearly labelled demo data |
| D-046 | Profile API is `/me/profile` only (no id in any applicant URL); DOB encrypted with AES-256-GCM bound to the row (AAD); income stored in paise; history stores field names, not values | FR-AUTH-02 (IDOR-safe by design), R§4.1, data minimisation |
| D-047 | Spring Boot's default in-memory user is disabled (`UserDetailsServiceAutoConfiguration` excluded) | DEF-018: no unused credentials |
| D-048 | Destructive colour token darkened to `oklch(0.52 0.21 27.3)` | DEF-014: WCAG AA contrast on tinted buttons |

## I. Decisions made during Phase 3 (2026-11-29)

| ID | Decision | Why |
|---|---|---|
| D-049 | One `scheme_versions` row holds a version's whole configuration (summary/benefits, form schema, document checklist, workflow stages, rule set) as **validated JSONB sections**, instead of separate tables per section | A version is published and pinned as a unit; one row + one content hash makes immutability and "which rules applied to this application?" trivial. Structure is enforced by `SchemeContentValidator` |
| D-050 | Immutability enforced twice: the service refuses edits outside DRAFT, and a **database trigger** blocks any change to a PUBLISHED/RETIRED row except PUBLISHED→RETIRED, and blocks deletes. One PUBLISHED version per scheme + academic year (partial unique index) | R§6.9: published configuration never changes; defence in depth against direct SQL |
| D-051 | **Dual approval:** the approver must differ from the creator and the submitter (service check + DB CHECK constraint). Approval with any NEEDS_VERIFICATION rule/parameter requires an explicit acknowledgement. Approving retires the previously published version for the same year | Conflict 4 / D-028, R§6.3; four-eyes on policy configuration |
| D-052 | Rule DSL v1.0 is a JSON tree with an allow-list of 15 operators, typed operands (`fact` `ns.name`, `param`, `const`, `DATE_DIFF`), depth ≤ 8 and ≤ 300 nodes; no code, SQL or eval. Every rule/parameter carries `source{ref, section/page}` and `verification`; `onUnknown` must be NEEDS_REVIEW; a VERIFIED rule cannot use an unverified parameter; a verified parameter needs a value | FR-ELG-02, D-028: missing or uncertain facts lead to officer review, never to rejection |
| D-053 | Workflow stage codes are fixed (INSTITUTE, UNIVERSITY, DISTRICT, STATE, MINISTRY), each mapped to one approved role, and each stage declares `canReject` | Conflicts 5 and 6 |
| D-054 | The Post-Matric (ST) DEMO configuration (SRC-001, academic year 2026-27, illustrative dates 1 Nov 2026–31 Mar 2027) is seeded as scheme.admin1 and **only submitted for review**. It is never auto-published; a team member must check it against the PDF and approve it as scheme.admin2. PMS-R07 (Top Class Institute exclusion) and its institute list stay NEEDS_VERIFICATION until the list is collected | "All extracted eligibility rules must be reviewed before being configured and published" |
| D-055 | Scheme admin routes are protected at **URL level** (`hasRole SCHEME_ADMIN`) as well as by method security; any other `/api/v1/admin/**` path is denied by default | DEF-020: request-body validation ran before method security, so unauthorised callers got field errors instead of 403 |
| D-056 | The public catalogue is read-only and anonymous, shows PUBLISHED versions only, and computes availability (UPCOMING/OPEN/CLOSED, both boundary days open) in IST | FR-SCH-01; consistent dates for all users |
| D-057 | Admin scheme editor edits each section as JSON with server-side validation and path-level issue lists; structured visual editors are deferred | Ships a safe, complete lifecycle now; a form builder UI is P2 polish (TD-10) |

## J. UI redesign decisions (2026-11-30, approved "go ahead" on docs/ui/UI-IMPLEMENTATION-PLAN.md as recommended)

| ID | Decision | Why |
|---|---|---|
| D-058 | Adopt the visual language of `TribalEduAI UI.pdf` (navy navigation bar, saffron demo strip, light-grey page, white cards, navy footer) through central tokens and shared shell components | Team-supplied visual reference; docs/ui/DESIGN-SYSTEM.md |
| D-059 | **Prototype branding only**: no "Government of India / Ministry of Tribal Affairs" identity, emblem, ministry copyright or NIC credits; the header states it is an SIH 2026 prototype, not an official Government service | Avoid impersonation; UI-DESIGN-REFERENCE §3.1 |
| D-060 | No client-side persona/role switcher; the guided walkthrough names the DEMO account for each step | A toggle would bypass authentication and RBAC |
| D-061 | Order: UI-1 foundation → UI-2 restyle existing screens → UI-3 scheme wizard + visual rule builder → UI-4 walkthrough, then Phase 4 with its UI. Screens without a backend are built with their phase, never as static mock-ups. The reference PDF is not committed (it shows another prototype's name and URL) | Approved plan |

## Log

- 2026-11-30 — UI plan approved; D-058…D-061 recorded.
- 2026-11-29 — Phase 3 implemented (scheme catalogue, versioned configuration, dual approval, rule DSL validator, Post-Matric DEMO seed in review); D-049…D-057 recorded.
- 2026-11-29 — Phase 2 implemented (identity, OTP, RBAC, profiles, admin, DEMO seed); D-037…D-048 recorded.
- 2026-11-28 — **User approved Conflicts 1–6, C-10 and C-11 individually** (AskUserQuestion). Phase 2 (identity, OTP, RBAC, profiles) unblocked.

- 2026-11-28 — Tracks A/B: conflicts 1–6 re-presented with guideline evidence (C2); C-10 (Aadhaar) and C-11 (scope) raised; still PENDING approval.
- 2026-11-28 — Capstone audit: 25 academic activities mapped (CAPSTONE-PROJECT-TRACKER.md); OD-P13…P18 raised; Phases 5b (integrity) and 6b (recommendation) plus the academic track added to TASK-TRACKER.
- 2026-11-28 — Phase 1 completed: Gemini accepted (OD-P02); D-013r and D-027 implemented; D-025r and D-030…D-036 recorded. Conflicts 1–6 still OPEN and must be approved before Phase 2.
- 2026-11-28 — Review round 1: OD-P03/P08/P10/P12, D-017 and D-024 accepted. Gemini vs Claude conflict raised. D-013r and D-027…D-029 proposed. Conflicts 1–6 presented for individual approval.
- 2026-11-28 — Phase 0: file created; D-001…D-010 accepted from the report; D-011…D-023 proposed; C-01…C-09 and OD-P01…P12 raised.
