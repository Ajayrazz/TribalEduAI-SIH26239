# ADR 0001 — Modular monolith + isolated AI service
**Status:** Accepted (report R§3.1; D-001). **Date:** 2026-11-28
**Context:** The workflow, eligibility and audit need strong transactional consistency. OCR and model workloads scale differently and use Python.
**Decision:** One Spring Boot application with package-per-module boundaries enforced by ArchUnit, plus a separate FastAPI AI service.
**Consequences:** One deployable to operate and simple transactions. Modules can be extracted later along their boundaries. Discipline is enforced by tests, not convention.
