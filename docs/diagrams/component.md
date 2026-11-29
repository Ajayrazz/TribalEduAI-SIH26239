# Component architecture — AS BUILT (Phase 1) + planned modules

Solid nodes exist in the repository today; nodes marked *(planned)* are package placeholders without logic.
```mermaid
flowchart TB
    subgraph WEB["apps/web — Next.js 16.4"]
        W1["[lang] routes · proxy.ts (EN/HI)"]
        W2["lib/api.ts (same-origin, CSRF)"]
        W3["Status page · design system"]
    end
    subgraph API["apps/api — Spring Boot 4.2 modular monolith"]
        direction TB
        SH["shared: web envelope · trace IDs · security · storage"]
        AU["audit: hash-chained log"]
        JB["jobs: outbox · dispatcher · callback"]
        SY["system: status · diagnostics"]
        PL["identity · applicant · reference · scheme · application · document · aiorchestration · eligibility · workflow · selection · fellowship · notification · grievance · knowledge · reporting · integrity (planned)"]
    end
    subgraph AIS["apps/ai-service — FastAPI (Python 3.11)"]
        A1["POST /v1/jobs · callback client"]
        A2["contracts (R§5.5)"]
        A3["llm: LlmProvider → RetrievalOnly · Gemini (planned)"]
        A4["OCR pipeline (planned)"]
    end
    PG[("PostgreSQL 17 + pgvector")]
    RD[("Redis 8")]
    S3[("S3 storage (RustFS)")]
    MP["Mailpit (SMTP sink)"]
    W2 -- "HTTPS /api/v1 (proxied)" --> SH
    JB -- "REST POST /v1/jobs" --> A1
    A1 -- "REST callback /internal/ai/jobs/{id}/result" --> JB
    API --> PG
    API --> RD
    API --> S3
    PL -. "Phase 10" .-> MP
    A3 -. "Phase 9" .-> GEM["Gemini API"]
```
Module boundaries are enforced by `ModuleBoundaryTest` (ArchUnit): `<module>.internal` is private, `shared` depends on no feature module, and there are no cycles.
