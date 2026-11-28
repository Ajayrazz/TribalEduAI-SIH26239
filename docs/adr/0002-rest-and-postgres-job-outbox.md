# ADR 0002 — REST + Postgres job outbox instead of a message broker
**Status:** Accepted (D-013r, D-024). **Date:** 2026-11-28
**Context:** The report allows "RabbitMQ or managed queue". The team asked for API ↔ AI communication over documented REST only, and for the simplest stack evaluators can run.
**Decision:** Jobs are written to a Postgres `jobs` table in the business transaction (outbox). A scheduled dispatcher claims due jobs with
`FOR UPDATE SKIP LOCKED` and POSTs them to the AI service (202). The AI service calls back to a token-protected internal endpoint. Retries use exponential
backoff; exhausted jobs become `DEAD`; jobs without a result are re-queued after a timeout; callbacks are idempotent on `resultId`.
**Consequences:** One fewer container. Delivery guarantees are visible in SQL. Throughput is bounded by the dispatcher interval and batch size, which is
ample for the pilot. If volumes grow, the dispatcher can publish to a broker without changing the producers.
