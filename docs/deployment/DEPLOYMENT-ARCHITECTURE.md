# Deployment architecture: single VM, provider-independent

**Status: DESIGN + validated configuration. Nothing has been provisioned or purchased** (team decision, 2026-11-28). Hosting is chosen only after
reviewing options, costs and SIH demonstration requirements. Production hosting for real applicant data remains a Ministry decision (report OD-05).

## 1. Approved shape
One Linux VM running the existing Docker Compose stack, plus an overlay, behind **Caddy** (automatic HTTPS). PostgreSQL and private object storage run on the
same VM in phase one. Configuration comes from the environment. There are health checks, JSON logs and scheduled backups. The design lets each component move to
managed services later without code changes, because the app already uses standard interfaces: JDBC, S3 API, SMTP, REST.

```mermaid
flowchart LR
    U["Users (browser)"] -- "HTTPS 443" --> C
    subgraph VM["Single VM (Docker Engine + Compose)"]
        C["Caddy<br/>TLS, HSTS, blocks /internal & /actuator"]
        W["web (Next.js)"]
        A["api (Spring Boot)"]
        AI["ai-service (FastAPI)"]
        P[("PostgreSQL + pgvector<br/>volume")]
        R[("Redis")]
        S[("S3 storage (RustFS)<br/>volume")]
        B["backup.sh (cron)"]
        C --> W -- "/api/* (internal network)" --> A
        A <--> AI
        A --> P
        A --> R
        A --> S
        B -.-> P
        B -.-> S
    end
    B -. "encrypted off-host copy" .-> X[("Backup storage<br/>(separate provider/account)")]
    AI -. "Phase 9: HTTPS" .-> G["Gemini API"]
    A -. "SMTP relay" .-> M["Email provider"]
```

## 2. Files (validated 2026-11-28)
| File | Purpose | Validation |
|---|---|---|
| infra/deploy/docker-compose.prod.yml | Adds Caddy; removes every other host port (`!reset`); sets `APP_ENV=production`, `DIAGNOSTICS_ENABLED=false`; rotates JSON logs | `docker compose … config --quiet` passes; only ports 80/443 are published |
| infra/deploy/Caddyfile | Automatic TLS for `$DOMAIN`, HSTS, compression, JSON access logs, 404 for internal/actuator/API-docs paths | `caddy validate`: "Valid configuration" |
| infra/deploy/backup.sh | `pg_dump -Fc` plus an object-store tarball with SHA-256 sums; local retention | `bash -n` passes. **Not yet run against a real VM.** |

## 3. Sizing evidence (measured, not estimated)
On 2026-11-28 the full stack was measured idle on the development machine (`docker stats`): api 366 MiB, web 62 MiB, postgres 58 MiB, ai-service 43 MiB, storage 26 MiB,
mailpit 15 MiB, redis 9 MiB, **about 0.6 GiB in total**. Images total about 2.3 GB. These numbers **do not** include PaddleOCR or embedding models (Phase 5/9), which will add
substantially. The model footprint will be measured when integrated, not assumed. A provisional target of **4 vCPU / 8 GB RAM / 80 GB disk** leaves headroom for OCR and an
optional ClamAV (about 1.5 GB). It will be confirmed with a load test (NFR-PERF-01).

## 4. Hosting options to review (no prices quoted; to be researched at decision time)
| Option | Fit | Considerations |
|---|---|---|
| Student/education credits on a major cloud | Demo | Credit limits and expiry; region (India) |
| Free/low-cost VM tiers | Demo | Free tiers usually lack the RAM for OCR models |
| University (LPU) infrastructure | Demo / academic | Ask the department; data policies |
| MeitY-empanelled government cloud | Production | Required for real data; Ministry decision (OD-05) |
Decision inputs: monthly cost, RAM for OCR, Indian region, HTTPS domain, evaluator access during SIH, and the backup destination.

## 5. Environments
| Env | Where | Data | Config |
|---|---|---|---|
| local | developer machines (`make up`) | synthetic only | `.env` from `make env` |
| ci | GitHub Actions (ephemeral) | synthetic only | generated `.env` |
| demo | single VM (when approved) | synthetic only, labelled DEMO | `/etc/tribaleduai/.env` (root-owned, 600), never in git |
| production | out of scope until authorised | — | secrets manager |

## 6. Operations
- **Health:** container health checks (`/actuator/health/readiness`, `/health`, web root). Caddy only starts after `web` is healthy.
- **Logs:** JSON, rotated (20 MB × 5 per service). Trace IDs correlate web → API → AI.
- **Deploy:** `git pull` of a tagged release, then `docker compose … up -d --build --wait`. A CI deploy job (SSH + compose) is added when the VM exists.
- **Backup:** nightly `backup.sh`; off-host encrypted copy; keep 14 days locally.
- **Restore drill** (to be executed and recorded in TESTING-AND-DEFECT-REGISTER before the demo):
  1. Start a clean stack.
  2. Run `pg_restore -c -d tribaleduai db-<stamp>.dump` inside the postgres container.
  3. Extract `objects-<stamp>.tar.gz` into the storage volume.
  4. Run `make smoke`.
  5. Verify the audit chain (`AuditService.verifyChain`).
- **Security:** only 80/443 open (host firewall); SSH keys only; automatic OS security updates; diagnostics disabled; internal routes blocked at the proxy.

## 7. Scaling path (no rework needed)
Managed PostgreSQL (JDBC URL) → managed S3 (endpoint/keys) → separate AI worker VM with GPU or more RAM (`AI_SERVICE_URL`) → multiple API replicas (the job dispatcher is already safe
across replicas thanks to `SKIP LOCKED`; sessions are already in Redis) → container orchestration if ever needed.
