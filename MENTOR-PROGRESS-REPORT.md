# Mentor Progress Report

| | |
|---|---|
| **Project title** | TribalEduAI — AI-Enabled Scholarship and Fellowship Management System for Scheduled Tribes |
| **Problem statement** | Smart India Hackathon 2026, SIH26239 |
| **Project type** | Final-year capstone project (team) |
| **Report date** | 29 November 2026 |
| **Reporting period** | Project inception to 29 November 2026 |
| **Current stage** | Phase 3 (scheme catalogue and versioned scheme configuration) implemented and tested; next: the first application workflow (Post-Matric) |
| **Overall progress** | Approximately 30% of the full capstone scope (method in §10) |

## 1. Project objective

The project aims to design and build a single, secure and auditable digital platform for Scheduled Tribe scholarship and
fellowship schemes. Applicants should be able to discover schemes, apply, upload documents and follow their application.
Officers at institute, district, state and ministry level should be able to verify applications through a configurable workflow.

Artificial intelligence is used only in a supporting role: reading uploaded documents, flagging inconsistencies, and answering
applicant questions from official guidelines. Every official decision (approval, rejection, selection) remains with an authorised
human officer. Eligibility is evaluated by a deterministic, versioned rule engine rather than a predictive model, so that every
outcome can be explained and reproduced.

## 2. Work completed

**Requirement analysis and planning.**
- The 35-page Implementation-Ready Technical Report was analysed section by section.
- Its requirements were consolidated with the team's product vision into a master plan, an assumptions and decisions log, and a phased task tracker.
- Nine conflicts between the report and the product vision were identified, for example in the user-role model and the handling of bank details. They have been put to the student team for explicit approval instead of being resolved silently.

**Architecture and foundation (Phase 1 of the development plan).** The full technical foundation has been built and verified:

- **Web application** (Next.js, React, TypeScript): bilingual English/Hindi interface, an accessible design system, and a live platform-status page.
- **Core backend** (Java 21, Spring Boot 4.2) as a *modular monolith*: 15 business modules with automatically enforced boundaries, so team members can work in parallel without interfering with each other.
- **Security baseline:** every route is closed by default, cross-site request forgery protection is on, and internal service calls are authenticated.
- **Tamper-evident audit log:** each record is cryptographically chained to the previous one, and the database refuses any modification or deletion.
- **AI service** (Python 3.11, FastAPI), communicating with the backend through documented REST interfaces. Work is queued in the database and delivered with automatic retries, and results are accepted only once (idempotency).
- **Swappable AI provider:** the language-model component sits behind a provider-independent interface, with Google Gemini as the first provider.
- **Grounded answers only:** when no official source supports an answer, the assistant explicitly declines to answer.
- **One-command deployment:** a Docker Compose setup with seven services (database, cache, file storage, email sink, backend, AI service, web).
- **Continuous integration** on GitHub Actions: builds and tests every component, scans for leaked credentials, and runs the full system in a browser on every change.

**Research and requirements (Tracks A and B, 28 November 2026).**
- *Official policy research:* eight Ministry of Tribal Affairs documents were downloaded from the official website and stored with integrity checksums: the
  Post-Matric Scholarship regulation (applicable from 1 April 2022), the National Fellowship guideline for 2021-22 to 2025-26, the 2023 fellowship-rate revision,
  the 2024 selection-criteria notice, and the 2025-26 notices. Eligibility conditions, required documents, benefits and verification workflow were transcribed with page references.
  Values that could not be confirmed (for example State-specific fee amounts and current HRA rates) are marked "needs verification" rather than assumed.
  The transcribed rules await review by a second team member before they are configured in the system.
- *Portal study:* the official SIH26239 text and the public pages of the National Scholarship Portal, the DBT Tribal portal, the National Tribal Fellowship portal and the
  National Overseas Scholarship portal were studied. Seven limitations of the current landscape were identified, such as separate portals per scheme, manual repeated verification,
  and long cycles (for example, NFST 2025-26 applications opened in August 2025 and the provisional merit list was published in July 2026).
- *Literature review:* 19 references (research papers, standards and official sources), each checked online for bibliographic accuracy, covering scholarship
  platforms, rule-based eligibility, OCR, duplicate and anomaly detection, retrieval-augmented generation, and accessibility. Six research gaps and a comparison matrix were derived.
- *Requirements:* twelve stakeholder roles were mapped to the roles named in the official guidelines, and a first Software Requirements Specification (v0.1) was written
  with 28 functional requirements, 12 use cases and 9 acceptance criteria.

**Diagrams and architecture.** System diagrams are maintained as text-based (Mermaid) diagrams inside the repository, so they stay version-controlled and are checked automatically:
use-case diagrams, data-flow diagrams (levels 0, 1 and 2), sequence diagrams, activity diagrams, and component and deployment diagrams. The ER diagram for the implemented
database is **generated automatically from the live database schema**, and continuous integration fails if it drifts. A single-server deployment design with HTTPS and backups was
prepared and its configuration validated. No server has been provisioned or purchased.

**User identity and access control (Phase 2, 29 November 2026).** After the team approved the role model and the six open design questions,
the first business capability was built and verified end to end:
- *Registration and email verification:* applicants register with an email address and confirm it with a six-digit one-time code. Codes are stored only in hashed form, expire after ten minutes, can be used once, and are limited in attempts and resends.
- *Secure sign-in:* passwords are hashed with Argon2id; accounts lock temporarily after repeated failures; responses do not reveal whether an email is registered; sessions are held on the server and can be revoked instantly (for example after a password reset).
- *Role-based access with jurisdiction:* twelve roles mirroring the official guideline roles. Each officer is limited to an institution, district or state; separation-of-duties rules stop one person from combining conflicting powers (for example scheme administration and final approval). Officer accounts are created by a system administrator and activated through an emailed set-up code.
- *Applicant profile:* a bilingual profile form with a completeness indicator. Date of birth is encrypted in the database, only the last four digits of a bank account are kept, and Aadhaar numbers are not collected, in line with the team's privacy decision. The edit history records which fields changed, not the values.
- *Audit:* every sign-in, failure, lockout, password reset, role change and denied access is written to the tamper-evident audit log.
- *Demonstration data:* clearly labelled DEMO accounts for every role and fictional demo institutions.

**Scheme management (Phase 3, 29 November 2026).**
- *Public scheme catalogue:* anyone can browse published schemes, filter by year, type and whether applications are open, and open a detail page. Every eligibility rule, benefit, document and verification stage shows the official guideline section and page it comes from, and whether it has been verified against the source.
- *Versioned configuration with four-eyes approval:* a scheme administrator drafts a version and submits it; a different administrator must approve it. Rules still marked "needs verification" must be explicitly acknowledged, and they can only send an application to officer review, never reject it. Once published, a version can no longer be changed: the database itself refuses the change.
- *Post-Matric Scholarship (ST):* the rules transcribed from the official 2022 guideline (9 eligibility rules, 7 documents, 3 verification stages, benefit rates) are loaded as DEMO data **in review**. They are not published until a second team member checks them against the PDF.

**Documentation.** Ten specification documents derived from the technical report, machine-readable API contracts, four
architecture decision records, setup guides for each module, a contribution guide for the team, and a register for official policy sources.

## 3. Work in progress

- Code review and merge of the Phase 2 and Phase 3 work.
- Second-person review of the Post-Matric configuration in the admin screen (approve as the second scheme administrator, or return it with notes).
- Team decision on login and registration rate limits for students sharing one internet connection (computer labs, hostels, service centres).
- Expanding the literature review and drafting wireframes.

## 4. Technical implementation highlights

| Aspect | Approach | Why |
|---|---|---|
| Architecture | Modular monolith + separate AI service | Consistent transactions for workflow and eligibility; AI can scale separately |
| Eligibility | Deterministic, versioned rules with three outcomes (pass, fail, needs review) | Explainable and reproducible; missing data never silently passes or fails |
| AI role | Assistive only; results stored as evidence for officer review | Accountability stays with authorised officials |
| Policy data | Rules transcribed from official guidelines, each with a source and page reference; unverifiable values marked "needs verification" | Prevents invented eligibility criteria |
| Data | Synthetic demonstration data only, labelled DEMO | Protects personal data; honest demonstration |

## 5. Modules completed and pending

| Module | Status |
|---|---|
| Technical foundation (architecture, deployment, CI, audit log, AI job pipeline) | Implemented and tested |
| Bilingual interface framework (English/Hindi) | Partially completed |
| Registration, email verification, login, role-based access, applicant profile, officer administration | **Implemented and tested** (code review pending) |
| Scheme management and discovery | **Implemented and tested** (code review pending; Post-Matric configuration awaiting team review) |
| Applications and document upload | Not started (designed; storage and pipeline ready) |
| OCR document processing | Contract and pipeline in place; OCR engine not yet integrated |
| Eligibility engine and scheme recommendation | Rule format defined and validated; evaluation engine not started |
| Multi-level officer verification | Not started (designed) |
| Fellowship tracking | Not started (designed) |
| Notifications and grievances | Not started |
| Admin analytics and reports | Not started |
| Fraud and duplicate detection | Not started (newly added to scope) |
| AI scholarship assistant | Provider interface and fallback done; retrieval and Gemini integration pending |

## 6. Testing performed

All results come from actual test runs (latest: 29 November 2026, Phase 3):
- **87 automated unit and integration tests** (58 backend, 18 web, 11 AI service), all passing. New tests cover the rule validator, the full approval lifecycle over the real API, the database refusing changes to published versions, and access control on every scheme endpoint.
- **44 browser end-to-end tests** (desktop and mobile). Each one passed in local runs, though not all in one run: repeated runs hit the system's own sign-up rate limit, which is working as intended. All 44 then passed together in one clean run in continuous integration. The new tests approve a scheme through the screens with two different administrators and check the public pages; accessibility scans report no WCAG 2.1 AA violations on the new pages.

Phase 2 results (29 November 2026):
- **66 automated unit and integration tests** (37 backend, 18 web, 11 AI service) and **32 browser end-to-end tests** on desktop and mobile, all passing. The browser tests run a real applicant journey (registration, reading the code from the local test mailbox, verification, sign-in, profile completion, sign-out) and an administrator creating a scoped officer. Automated WCAG 2.1 AA scans report no violations on any page.

Earlier foundation results (28 November 2026):
- **38 automated unit and integration tests:** 14 backend, 11 AI service, 13 web. All pass.
- **14 browser-based end-to-end tests** on desktop and mobile viewports, including automated WCAG 2.1 AA accessibility scans. All pass, with no accessibility violations detected on the existing pages.
- **11-point smoke test** of the running system, including the round trip from the backend to the AI service and back. All pass.

Testing so far covers the foundation only. Feature tests will be added as each module is built.
Details: [TESTING-AND-DEFECT-REGISTER.md](TESTING-AND-DEFECT-REGISTER.md).

## 7. Issues encountered and solutions

| Issue | Resolution |
|---|---|
| MinIO, the planned file-storage product, no longer publishes community images | Replaced by RustFS. The code uses the standard S3 interface, so any S3-compatible storage can be used. |
| Port conflicts with other software on the development machine | All network ports made configurable |
| A pinned Java image was not available for Apple Silicon | Pinned an image version that supports all platforms |
| Automated dependency updates proposed incompatible runtime upgrades | Update policy restricted to approved runtime versions (pending merge) |
| The official government site could not be read by the research tool because of a certificate-chain problem | Documents downloaded through the operating system's verified trust store, with checksums recorded |
| Both pilot schemes require Aadhaar, but the system design must not store Aadhaar without authorisation | Raised as a design decision for the team (not assumed) |
| Testing found that the session cookie was missing its HttpOnly/SameSite protection, because of a framework configuration change | Cookie policy set explicitly and verified by an automated test |
| Automated accessibility testing found insufficient colour contrast on some buttons | Colour token recalculated to meet WCAG AA in all states |
| Testing found that a signed-in user without the scheme-administrator role could see validation messages from an admin endpoint before being refused | Role check moved in front of input validation; all other admin paths denied by default |
| Twenty-two defects in total found and recorded | Twenty-one resolved, mitigated or worked around; one fix awaiting merge |

## 8. Upcoming milestones

The SIH demonstration date is not yet confirmed, so durations are estimates.
1. **Requirements and design documents** (research review, SRS, diagrams, wireframes): starting now, in parallel with development.
2. ~~Login and role-based access~~: **completed 29 November 2026** (tested; awaiting code review and merge).
3. ~~Scheme catalogue and configuration~~: **completed 29 November 2026** (tested; awaiting code review, and team review of the Post-Matric rules).
4. **First end-to-end workflow** (M2) for the Post-Matric Scholarship: register → apply → upload → eligibility → officer review → deficiency → approval → status tracking. About 2 weeks.
5. **Full workflow, fellowship and notifications** (M3), **OCR and AI assistant** (M4), **hardening and demonstration** (M5).

## 9. Risks and dependencies

| Risk / dependency | Impact | Mitigation |
|---|---|---|
| Official scheme guidelines must be collected and verified manually | Eligibility rules cannot be configured without them | A policy workstream starts now; unverifiable rules are marked "needs verification" |
| Role-model approval | Resolved 28 November 2026 (approved individually) | — |
| No authorised government integrations (Aadhaar, DigiLocker, NSP, DBT) | Real verification is not possible | Integrations are designed as replaceable adapters; demonstrations use clearly labelled mock data |
| OCR accuracy on real-world Indian certificates | AI feature quality | Synthetic evaluation set; low-confidence fields always go to officer review |
| Demonstration date unknown | Scheduling | Priority on a complete end-to-end workflow before optional features |

## 10. Overall progress

Progress is measured over the 25 capstone activities (research, design, development, AI, testing and academic documentation).
Each activity gets an estimated completion percentage, and only verified work counts. The unweighted average is about **30%**
(about 12% at the first audit, 22% after the research and design work, 28% after Phase 2, 30% after Phase 3). Registration, sign-in,
role-based access, the applicant profile and the scheme catalogue with approved, versioned scheme configuration now work end to end.
Applications, document upload, eligibility evaluation and the verification workflow are still ahead. The per-activity breakdown is maintained in [CAPSTONE-PROJECT-TRACKER.md](CAPSTONE-PROJECT-TRACKER.md).
