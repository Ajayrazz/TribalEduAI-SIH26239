# TribalEduAI

**AI-enabled Scholarship & Fellowship Management System for Scheduled Tribe students**
Smart India Hackathon 2026 · Problem statement **SIH26239**

> **DEMO / PROTOTYPE.** All data in this repository and in the running stack is synthetic.
> This is not an official Government of India system, and nothing here represents real beneficiary records,
> official decisions or authorised government integrations.

TribalEduAI is one configurable, auditable platform for the whole scholarship lifecycle: scheme discovery, applications,
document upload, AI-assisted document checks, deterministic eligibility, multi-level officer scrutiny, selection,
authorised decisions, fellowship tracking, grievances and analytics.
**AI assists; authorised people decide.**

## Quick start (evaluators)

Full step-by-step guide with all DEMO logins: **[GETTING-STARTED.md](GETTING-STARTED.md)**.

Requirements: Docker Desktop (≈ 6 GB RAM for Docker), `make`, `openssl`, and `python3` for the smoke test.

```bash
git clone https://github.com/Ajayrazz/TribalEduAI-SIH26239.git
cd TribalEduAI-SIH26239
make up        # creates .env with random local secrets, builds and starts everything
make smoke     # end-to-end check: web → api → db/redis/storage/ai → job round trip
```

Open **http://localhost:3000**. The status page (`/en/system`) shows live component health and runs an AI round-trip test.

| Service | URL (127.0.0.1 only) | Notes |
|---|---|---|
| Web (Next.js) | http://localhost:3000 | English `/en`, Hindi `/hi` |
| Core API (Spring Boot) | http://localhost:8080 | Swagger UI: `/swagger-ui.html` |
| AI service (FastAPI) | http://localhost:8000 | internal; `/health` |
| Mailpit (email sink) | http://localhost:8026 | captured emails, never delivered |
| Object storage console (RustFS) | http://localhost:9011 | private bucket |

### DEMO accounts (local only)
`make up` seeds one account per role on the reserved `.test` domain, e.g. `applicant.demo@tribaleduai.test`, `institute.ranchi.demo@tribaleduai.test`,
`district.ranchi.demo@…`, `state.jharkhand.demo@…`, `ministry.demo@…`, `committee.demo@…`, `approver.demo@…`, `scheme.admin1.demo@…`, `scheme.admin2.demo@…`,
`fellowship.demo@…`, `grievance.demo@…`, `auditor.demo@…`, `sysadmin.demo@…`. The password is the value of `DEMO_ACCOUNT_PASSWORD` in your generated `.env`.
Emails (OTP codes, officer set-up codes) are captured by Mailpit at http://localhost:8026 and never delivered. Institutions are fictional and marked "(DEMO)".

If a port clashes with other software, change it in `.env` (`*_HOST_PORT`). `make help` lists every command.
`make reset-demo` **deletes local data volumes** and starts a clean stack.

## Architecture

The core is a modular monolith (Spring Boot, Java 21) with an isolated Python AI service (FastAPI, Python 3.11).
Both use PostgreSQL 17 with pgvector, Redis and S3-compatible private storage. The API and the AI service talk only
through documented REST contracts ([docs/api](docs/api)). Full details: [MASTER-PLAN.md](MASTER-PLAN.md) and
[docs/SYSTEM-ARCHITECTURE.md](docs/SYSTEM-ARCHITECTURE.md).

```
apps/web          Next.js 16 · TypeScript · Tailwind 4 · shadcn/ui   → docs/setup/web.md
apps/api          Spring Boot 4.2 · Java 21 · Flyway · Spring Security → docs/setup/api.md
apps/ai-service   FastAPI · Python 3.11 · OCR/RAG (phased)             → docs/setup/ai-service.md
infra/            docker-compose stack                                 → docs/setup/infra.md
docs/             specifications, API contracts, ADRs, policy sources
scripts/          smoke test, contract check
tests/e2e         Playwright browser + accessibility tests
```

## Project documents

| File | Purpose |
|---|---|
| [PROJECT-CONTEXT.md](PROJECT-CONTEXT.md) | What the product is, the data sources and the guardrails. Read this first. |
| [MASTER-PLAN.md](MASTER-PLAN.md) | Architecture, data model, API boundaries, phases, milestones |
| [TASK-TRACKER.md](TASK-TRACKER.md) | Shared task list |
| [DECISIONS.md](DECISIONS.md) | Accepted, proposed and open decisions |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Team workflow: branches, PRs, migrations, contracts |
| [CHANGELOG.md](CHANGELOG.md) | Release notes |
| [CAPSTONE-PROJECT-TRACKER.md](CAPSTONE-PROJECT-TRACKER.md) | 25 capstone activities, traceability matrix |
| [MENTOR-PROGRESS-REPORT.md](MENTOR-PROGRESS-REPORT.md) | Progress report for the academic mentor |
| [WEEKLY-PROGRESS-LOG.md](WEEKLY-PROGRESS-LOG.md) · [TECHNICAL-DECISIONS.md](TECHNICAL-DECISIONS.md) · [TESTING-AND-DEFECT-REGISTER.md](TESTING-AND-DEFECT-REGISTER.md) · [CAPSTONE-DELIVERABLES.md](CAPSTONE-DELIVERABLES.md) | Academic tracking |
| [docs/](docs) | The ten specification documents derived from the Implementation-Ready Report |

## Tests

```bash
make test        # api (JUnit + Testcontainers + ArchUnit), web (lint, typecheck, Vitest), ai (ruff + pytest in py3.11)
make smoke       # against the running stack
make contracts   # running APIs vs committed OpenAPI contracts
make e2e         # Playwright + axe accessibility checks (desktop & mobile)
```

## Status

**Phase 1 (Foundation) and Phase 2 (identity, email OTP, scoped roles, applicant profile) are implemented and tested.** Schemes, applications and the
verification workflow follow the phases in [MASTER-PLAN.md](MASTER-PLAN.md).
