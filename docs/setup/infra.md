# Setup — Infrastructure (`infra/`)
`infra/docker-compose.yml` runs the full stack. Use the Makefile wrappers:

| Command | Effect |
|---|---|
| `make up` | create `.env` (random local secrets) if missing, build and start everything, wait for health checks |
| `make up-scan` | same, plus ClamAV (`scan` profile, about 1.5 GB RAM) |
| `make ps` / `make logs` | status / follow logs |
| `make smoke` | end-to-end smoke test |
| `make down` | stop (data kept) |
| `make reset-demo` | **delete all local volumes** and start fresh |

Images are pinned: `pgvector/pgvector:0.8.7-pg17`, `redis:8.6.8`, `rustfs/rustfs:1.0.7`, `axllent/mailpit:v1.34.0`,
`clamav/clamav:1.5.5-debian`, `eclipse-temurin:21.0.11_10`, `python:3.11.18-slim`, `node:24-alpine`.
Host ports are bound to 127.0.0.1 and configurable in `.env` (`WEB_HOST_PORT`, `API_HOST_PORT`, `AI_HOST_PORT`, `POSTGRES_HOST_PORT`,
`OBJECT_STORAGE_HOST_PORT`, `OBJECT_STORAGE_CONSOLE_HOST_PORT`, `MAILPIT_HOST_PORT`).
