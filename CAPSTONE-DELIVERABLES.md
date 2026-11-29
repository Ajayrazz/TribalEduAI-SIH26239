# CAPSTONE-DELIVERABLES.md — TribalEduAI

Checklist of academic deliverables. ☐ not started · ◐ partial · ☑ done (with evidence). Updated 2026-11-28 (Tracks A and B).

**Policy research (Track B):** [source register](docs/policy-sources/SOURCE-REGISTER.md) (8 official documents, SHA-256) · [Post-Matric rules](docs/policy-sources/POST-MATRIC-ST.md) · [NFST rules](docs/policy-sources/NFST.md): transcribed, second-person review pending.

| # | Deliverable | Status | Location / evidence | Remaining |
|---|---|---|---|---|
| 1 | Research review (PS 26239 + existing portals) | ◐ | [docs/academic/01-portal-study.md](docs/academic/01-portal-study.md) | Logged-in screens, NOS guideline |
| 2 | Literature review and gap analysis + comparison matrix | ◐ | [docs/academic/02-literature-review.md](docs/academic/02-literature-review.md) (19 verified refs) | Expand Indian e-governance literature |
| 3 | Stakeholder requirements | ◐ | [docs/academic/03-stakeholder-requirements.md](docs/academic/03-stakeholder-requirements.md) | Role-model approval; interviews |
| 4 | SRS | ◐ | [docs/academic/04-SRS.md](docs/academic/04-SRS.md) v0.1 | Review; finalise after conflicts |
| 5 | Architecture | ◐ | docs/SYSTEM-ARCHITECTURE.md, [component](docs/diagrams/component.md), [deployment](docs/deployment/DEPLOYMENT-ARCHITECTURE.md) | OCR/LLM integration validation |
| 6 | UI/UX wireframes | ☐ | docs/UI-UX-SPECIFICATION.md (IA + design system only) | Wireframes for 11 screen groups (no Figma claimed) |
| 7 | Database schema | ◐ | migration V20261128120000, docs/DATABASE-DESIGN.md | Remaining tables (built phase by phase) |
| 8 | ER diagram | ◐ | [er-current](docs/diagrams/er-current.md) (generated, CI-checked) · [er-planned](docs/diagrams/er-planned.md) | Grows with each migration |
| 9 | API documentation | ◐ | docs/api/openapi.json, ai-service.openapi.json, docs/API-SPECIFICATION.md | Examples, auth flows, remaining endpoints |
| 10 | DFD diagrams (L0, L1, L2) | ☑ draft | [docs/diagrams/dfd.md](docs/diagrams/dfd.md) | More L2s as modules are built |
| 11 | Use-case, activity, sequence, component diagrams | ☑ draft | [use-case](docs/diagrams/use-case.md) · [activity](docs/diagrams/activity.md) · [sequence](docs/diagrams/sequence.md) · [component](docs/diagrams/component.md) | Update as features land |
| 12 | Application modules | ◐ | foundation + **identity, roles, applicant profile, officer admin (Phase 2)** + **scheme catalogue and dual-approved scheme versions (Phase 3)** | Applications, workflow, fellowship, grievances, analytics |
| 13 | AI modules (OCR, eligibility/recommendation, fraud detection, chatbot) | ◐ | contracts, pipeline, LLM interface | Engines and evaluation |
| 14 | Testing (unit, integration, E2E, UAT, defect register) | ◐ | TESTING-AND-DEFECT-REGISTER.md | Feature tests, UAT |
| 15 | Deployment (CI/CD, cloud) | ◐ | Compose, CI, [single-VM design](docs/deployment/DEPLOYMENT-ARCHITECTURE.md) + validated configs | Hosting decision; deploy; restore drill |
| 16 | Black Book (33 sections) | ◐ outline | [docs/academic/black-book/OUTLINE.md](docs/academic/black-book/OUTLINE.md) | LPU template, team details, chapters |
| 17 | Presentation | ☐ | — | After M2 |
| 18 | Demo video | ☐ | — | After M2; must show the real working application |
| 19 | Research paper draft | ☐ | — | Needs real evaluation results |

**Tracking documents (this system):** CAPSTONE-PROJECT-TRACKER.md ☑ · MENTOR-PROGRESS-REPORT.md ☑ · WEEKLY-PROGRESS-LOG.md ☑ ·
TECHNICAL-DECISIONS.md ☑ · TESTING-AND-DEFECT-REGISTER.md ☑ · CAPSTONE-DELIVERABLES.md ☑
