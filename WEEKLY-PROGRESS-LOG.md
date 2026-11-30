# WEEKLY-PROGRESS-LOG.md — TribalEduAI

Chronological record from the actual start of tracked development. Earlier work is not reconstructed.
Add a new week at the top of the log (below this note) every week.

---

## Week 1 — 28 Nov 2026 to 4 Dec 2026 (in progress)

**Objectives**
- Analyse the Implementation-Ready Technical Report and turn it into an executable plan.
- Build and verify the technical foundation (Phase 1).
- Set up academic tracking and mentor reporting.

**Work completed (as of 28 Nov 2026)**
- Analysed the full technical report. Created MASTER-PLAN, PROJECT-CONTEXT, DECISIONS and TASK-TRACKER.
- Team decisions recorded: Google Gemini as the first LLM provider; pilot schemes Post-Matric Scholarship (ST) and NFST; Java 21; Python 3.11 AI service; GitHub with CI.
- Built the Phase 1 foundation: web app (Next.js, EN/HI), core API (Spring Boot 4.2), AI service (FastAPI), PostgreSQL + pgvector, Redis, S3 storage, Docker Compose.
- Implemented the tamper-evident audit log and the asynchronous AI job pipeline with retries and idempotency.
- Set up GitHub Actions CI. Pushed to `github.com/Ajayrazz/TribalEduAI-SIH26239`; the first CI run passed.
- Wrote the specification documents, API contracts and ADRs.
- Created the capstone tracking documents (this log, tracker, mentor report, test register, technical decisions, deliverables).

**Work completed (28 Nov 2026, afternoon: Tracks A and B)**
- **Policy research:** collected 8 official MoTA documents (Post-Matric 2022 regulation; NFST 2021-22 to 2025-26 guideline; 2023 rate revision; 2024 selection-criteria
  notice; 2025-26 notices) with SHA-256 checksums. Transcribed the eligibility, documents, benefits and workflow rules with page references, marking NEEDS_VERIFICATION items.
- **Research:** portal study (SIH26239 text verified; NSP, DBT Tribal, NFST and NOS portals); literature review with 19 verified references; gap analysis; comparison matrix.
- **Requirements:** stakeholder requirements (12 roles mapped to official roles); SRS v0.1.
- **Design:** Mermaid diagrams (use-case, DFD L0/L1/L2, sequence, activity, component, deployment); ER generated from the live database with a CI sync check.
- **Deployment:** single-VM, provider-independent design with a validated prod overlay, Caddyfile and backup script. Nothing provisioned.
- **Quality:** CI now checks links, Mermaid rendering and ER sync.

**Work completed (29 Nov 2026: Phase 2, identity and access)**
- Conflicts 1–6, C-10 (Aadhaar declaration only) and C-11 (Post-Matric first, then NFST) approved individually by the team.
- Implemented: registration + email OTP, Argon2id login with lockout, password reset with session revocation, Redis sessions, 12 scoped roles with separation of duties,
  admin-created officers with set-up codes, applicant profile (encrypted DOB, bank last 4 only), localised emails (EN/HI), SMS interface (DEMO stub), audit of all auth events,
  DEMO seed (13 role accounts, fictional institutions).
- Web: register, verify, login, forgot/reset password, account dashboard, profile, admin users; EN/HI; path-preserving language switch.
- Tests: API 37, web 18, E2E 32 (desktop + mobile, incl. axe), smoke 11, all passing. 7 defects found and fixed (DEF-012…018), including a missing HttpOnly flag on the session cookie.

**Work completed (29 Nov 2026: Phase 3, scheme catalogue and configuration)**
- Implemented scheme versions with a DRAFT → IN_REVIEW → PUBLISHED → RETIRED lifecycle, dual approval (author, submitter and approver must differ),
  acknowledgement of "needs verification" items, and a database trigger that makes published versions immutable.
- Rule format v1.0 with a validator: allow-listed operators only, a source citation and verification status on every rule, unknown facts always go to officer review.
- Public catalogue and scheme detail pages (EN/HI) with source citations and verification badges; admin screens for drafting, checking, submitting, approving, returning and retiring.
- Post-Matric (ST) rules transcribed from SRC-001 seeded as DEMO **in review only**; a team member must approve it as the second scheme administrator.
- Tests: API 58, web 18, AI 11, smoke 13 all passing; 44/44 E2E passed in one clean CI run (46241494326).
  4 defects logged (DEF-020…023), including validation errors shown before the 403 on admin routes.

**Work completed (30 Nov 2026: UI redesign, UI-1 and UI-2)**
- Audited the team's 12-page visual reference and wrote the UI design reference, design system, plan and status (docs/ui). Approved: prototype branding only (no Government identity), no role switcher (D-058…D-061).
- New portal shell (identity header, role-aware navy navigation, saffron DEMO strip, navy footer) with computed WCAG contrast; restyled home, student dashboard (real profile data), scheme directory and detail, profile cards and scheme administration.
- 5 defects found and fixed (DEF-024…028), two of them mobile usability bugs (an icon and the header blocking taps), caught by the E2E suite on mobile.
- CI green on main: 44/44 E2E including accessibility scans (run 46348095269).

**Key findings:** (1) SIH26239 names NFST and NOS (MoTA-run) as its example schemes, while Post-Matric is State-run. (2) The Post-Matric guideline lets officers at every level
**reject** with reasons, which affects Conflict 6. (3) NFST requires UGC/CSIR-NET from 2025-26, with 50/50 merit scoring. (4) Both schemes require Aadhaar, which conflicts with the no-Aadhaar design (new C-10).

**Modules developed:** platform foundation (audit, jobs, system status, security baseline), AI-service job intake, LLM provider interface, bilingual web shell.

**Technical challenges → solutions**
- MinIO images discontinued → RustFS (S3-compatible).
- Spring Boot 3.5 no longer offered → Spring Boot 4.2 (current stable).
- Port conflicts and missing arm64 images → configurable ports; multi-arch image pins.
- Dependabot proposing incompatible runtime upgrades → restricted update policy (PR #14).

**Testing performed:** 38 unit/integration tests, 14 E2E + accessibility tests, 11 smoke checks. All pass (see TESTING-AND-DEFECT-REGISTER.md).

**Deliverables:** working foundation (commit `9a6038a`), CI pipeline, documentation set, tracking documents.

**Next week's plan** (subject to team approval)
- ~~Approve the role model; implement registration, login, email OTP, RBAC~~ (done 29 Nov).
- ~~Phase 3: scheme catalogue and versioned scheme configuration~~ (done 29 Nov; Post-Matric DEMO awaiting second-person review in the admin screen).
- Phase 4: Post-Matric application (dynamic form from the published version, drafts, document upload, submission).
- Team decision on rate limits for shared IPs (TD-11).
- Start the research documents: portal study and the literature review with verified references.
- Collect the official Post-Matric and NFST guidelines into the policy-source register.
- First diagrams: use case, DFD level 0/1, ER for the Phase 2–4 schema.
