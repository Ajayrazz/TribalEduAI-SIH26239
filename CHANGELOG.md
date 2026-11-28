# Changelog

All notable changes are documented here. Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [0.1.0] — 2026-11-28 — Phase 1: Foundation

### Added
- Monorepo layout: `apps/web`, `apps/api`, `apps/ai-service`, `infra`, `docs`, `scripts`, `tests/e2e`.
- **Core API** (Spring Boot 4.2, Java 21):
  - module skeleton for all 15 domain modules, with ArchUnit boundary tests
  - standard response and error envelopes, trace-ID propagation, Spring Security baseline (closed by default, SPA CSRF,
    service-token-authenticated `/internal/**`)
  - Flyway baseline: pgcrypto and vector extensions, an append-only hash-chained `audit_events` table protected by triggers,
    a `jobs` outbox and `processed_messages`
  - REST job dispatcher to the AI service with retries, exponential backoff, a dead-letter state and stale-job requeue;
    the result callback is idempotent and audited
  - `/api/v1/system/status` and local-only AI round-trip diagnostics
  - private S3-compatible bucket bootstrap
- **AI service** (FastAPI, Python 3.11, pinned lockfiles):
  - `POST /v1/jobs` (202 Accepted plus a callback), with callback-URL allow-listing to prevent SSRF
  - a PING job and a stub document pipeline that follows the R§5.5 contract and always routes documents to human review
  - a provider-independent `LlmProvider` interface with a retrieval-only fallback (EN/HI); Gemini is configured as the first provider
  - centralised, versioned prompts
- **Web** (Next.js 16.4):
  - English and Hindi locale routing
  - design tokens (WCAG AA contrast) and a DEMO banner
  - accessible platform-status page with an AI round-trip test
- **Infra**: one-command Docker Compose stack (PostgreSQL 17 + pgvector, Redis 8, RustFS, Mailpit, optional ClamAV) with
  health checks and configurable host ports.
- **Quality**: 14 backend tests, 11 AI-service tests, 13 web unit tests, 14 Playwright E2E and axe accessibility tests
  (desktop and mobile), a smoke-test script, an OpenAPI contract drift check, and a GitHub Actions CI pipeline with a single `ci-ok` gate.
- Documentation set, ADRs, policy-source register and GitHub collaboration templates.
