# 03 — System architecture
Source: R§3, with deviations recorded in DECISIONS (D-013r, D-024, D-025, D-031).

## Decision
A modular monolith (Spring Boot) for transactions, workflow and eligibility, plus a separately deployable Python AI service.
No microservice decomposition (R§3.1).

## Logical view (as built)
```
Browser ──HTTPS──▶ Next.js (apps/web)  ── /api/* same-origin proxy ──▶ Spring Boot (apps/api)
                                                                        │  JDBC        │ S3 API         │ Redis
                                                                   PostgreSQL 17     RustFS (private)  sessions/rate limits
                                                                   + pgvector
                                                                        │ jobs outbox → dispatcher
                                                                        ▼  REST POST /v1/jobs (service token)
                                                               FastAPI AI service (apps/ai-service)
                                                                        │  REST callback /internal/ai/jobs/{id}/result
                                                                        ▼
                                                               stored as evidence (never decision state)
```

## Components
| Component | Technology | Boundary |
|---|---|---|
| Web | Next.js 16.4, React 19, TS, Tailwind 4, shadcn/ui | UI only; no authoritative rule evaluation |
| Core API | Java 21, Spring Boot 4.2, Spring Security 7, Flyway | auth, workflow, eligibility, audit, all writes |
| AI service | Python 3.11, FastAPI | OCR/classification/extraction/RAG; no decision authority |
| Database | PostgreSQL 17 + pgvector 0.8 | source of truth |
| Object storage | S3-compatible (RustFS locally) | private buckets; signed URLs from Phase 4 |
| Async work | Postgres `jobs` outbox + REST | replaces RabbitMQ (D-013r) |
| Cache/sessions | Redis 8 | sessions, rate limits |
| Email | Mailpit locally | captured, never delivered |
| Malware scan | ClamAV (compose profile `scan`) | wired into the upload pipeline in Phase 4 |

## Backend modules (R§3.6)
`identity · applicant · reference · scheme · application · document · aiorchestration · eligibility · workflow · selection ·
fellowship · notification · grievance · knowledge · reporting` plus the platform modules `audit · jobs · system · shared`.
ArchUnit enforces that `<module>.internal` is private, that `shared` has no feature dependencies, and that there are no cycles.

## Key patterns (R§3.7)
| Pattern | Implementation |
|---|---|
| Transactional outbox | `JobService.enqueue` writes the job and the audit row in the caller's transaction |
| Safe multi-replica dispatch | `UPDATE … WHERE id IN (SELECT … FOR UPDATE SKIP LOCKED)` |
| Retry and dead-letter | exponential backoff (2^n s, capped at 300 s); `DEAD` after `max_attempts`; stale DISPATCHED jobs re-queued after 2 min |
| Idempotent consumers | `processed_messages(consumer, message_id)`; AI side keeps a bounded job-ID guard |
| Optimistic locking | `row_version` on aggregates (Phase 4+) |
| Immutable policy versions | DB trigger plus service guard (Phase 3) |
| Human in the loop | AI results are stored as job output and ingested as evidence; no code path from AI to decisions |
| Adapters behind flags | LLM providers; DigiLocker/NSP/DBT later |

## Document-processing sequence (R§3.8)
Request upload session → PENDING record → short-lived upload URL → upload to quarantine → completion → **job enqueued** →
AI: scan → classify → OCR → extract → **callback** → evidence stored → officer review task → officer confirms or corrects → audit.
Phase 1 implements the bold steps end to end with a stub pipeline.

## Environments (R§3.9)
`local` (Compose, synthetic only) → `dev` → `staging` → `production`. Production hosting, MeitY empanelment and network
segmentation are policy-owner decisions (OD-05).

## Architecture acceptance criteria (R§3.10)
| Criterion | Status |
|---|---|
| Core transactions in Spring Boot + PostgreSQL | ✅ |
| AI is asynchronous and cannot change decision state | ✅ |
| Every queued message has a unique ID and a retry/DLQ policy | ✅ |
| Document storage is private and not listable | ✅ bucket is private; no public policy |
| External integrations can be disabled | ✅ LLM falls back to retrieval-only |
| Local stack starts with documented Compose commands | ✅ `make up` |
| A trace ID connects request → job → AI result | ✅ `X-Trace-Id` → `jobs.correlation_id` → callback header |
