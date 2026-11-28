# 10 — Implementation roadmap
Source: R§10, reconciled with the master prompt's 12 phases. The live plan is [MASTER-PLAN.md](../MASTER-PLAN.md) §7–§9, and tasks are in
[TASK-TRACKER.md](../TASK-TRACKER.md).

## Strategy (R§10.1)
Deliver one thin vertical slice end to end first (milestone **M2**), then add depth. Reliability and transparent policy handling matter more
than the number of modules.

## Phase ↔ report mapping
| Phase | Report phase | Exit criteria |
|---|---|---|
| 0 Planning | P0 | ✅ plan approved |
| 1 Foundation | P1 | ✅ stack up with one command; health and round trip; CI |
| 2 Auth, RBAC, profiles | P1–P2 | IDOR suite green |
| 3 Schemes | P2 | dual-approved immutable versions |
| 4 Applications | P2–P3 | idempotent submit pinned to a version |
| 5 Document AI | P3 | traceable extraction; low confidence → review |
| 6 Eligibility | P4 | golden + boundary + replay tests |
| 7 Scrutiny | P4 | multi-stage + deficiency loop |
| 8 Selection & fellowship | P4–P5 | authority-only decisions; award lifecycle |
| 9 RAG (Gemini) | P6 | cited answers, abstention, EN/HI |
| 10 Notifications, grievances, analytics | P5 | outbox delivery; dashboards |
| 11 Hardening & demo | P7 | R§10.9 checklist |

## Testing strategy (R§10.5)
Unit · integration (Testcontainers) · contract (OpenAPI drift) · E2E (Playwright) · security (IDOR, CSRF, upload abuse, prompt injection) ·
AI evaluation · accessibility (axe plus manual) · resilience (retry, duplicate, outage).

## CI/CD (R§10.6)
Implemented in `.github/workflows/ci.yml`: path-filtered jobs per app, gitleaks, a full-stack job (Compose up → smoke → contract check → E2E + axe),
and a single `ci-ok` required check. Planned: SBOM, image scanning, signed images, staging deploys.

## Definition of done (R§10.7)
Ready: actor, value, acceptance criteria, policy source, data classification. Done: reviewed, tested, security assessed, audit events,
docs and contracts updated, accessibility checked. Policy done: official source attached, year recorded, rules validated, second-person approval,
published version frozen. AI done: evaluation report, versions, thresholds, fallback and review path.

## Demo plan (R§10.8)
A 7–10 minute script covering catalogue, scheme detail, application and upload, OCR with a flagged mismatch, rule-by-rule eligibility, deficiency loop,
decision and timeline, audit and dashboard, cited FAQ answer, and security and accessibility. It is finalised in Phase 11 with `make reset-demo` for repeatability.
