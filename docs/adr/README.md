# Architecture decision records
The decision log is [DECISIONS.md](../../DECISIONS.md). Decisions with lasting architectural impact also get an ADR here.
Format: context → decision → consequences. ADRs are never edited after acceptance; they are superseded by a new ADR instead.

| ADR | Title | Status |
|---|---|---|
| [0001](0001-modular-monolith.md) | Modular monolith + isolated AI service | Accepted |
| [0002](0002-rest-and-postgres-job-outbox.md) | REST + Postgres job outbox instead of a message broker | Accepted |
| [0003](0003-llm-provider-interface-gemini-first.md) | Provider-independent LLM interface, Gemini first | Accepted |
| [0004](0004-s3-compatible-storage-rustfs.md) | S3-compatible storage; RustFS locally | Accepted |
