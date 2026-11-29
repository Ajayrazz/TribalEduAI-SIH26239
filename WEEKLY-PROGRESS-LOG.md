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
- Approve the role model (Conflicts 1–6). Implement registration, login, email OTP and role-based access.
- Start the research documents: portal study and the literature review with verified references.
- Collect the official Post-Matric and NFST guidelines into the policy-source register.
- First diagrams: use case, DFD level 0/1, ER for the Phase 2–4 schema.
