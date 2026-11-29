# Getting started — run TribalEduAI locally

Step-by-step guide for team members, mentors and evaluators: start the full application on your own computer, sign in with the
DEMO accounts, and try the main journeys. Everything runs locally in Docker; nothing is deployed to the internet.

> **DEMO only.** All accounts, institutions and scheme dates are synthetic and labelled DEMO. Do not enter real personal data,
> Aadhaar numbers or real bank details.

---

## 1. Prerequisites (one time)

| Tool | Why | Check |
|---|---|---|
| **Docker Desktop** (running) | Runs all 7 services | `docker info` |
| **Git** | Get the code | `git --version` |
| **make** | Shortcut commands (preinstalled on macOS/Linux; on Windows use WSL 2) | `make --version` |
| **openssl** | `make env` uses it to generate local secrets (preinstalled on macOS/Linux) | `openssl version` |
| **python3** | Used by the smoke test | `python3 --version` |

Give Docker about 6 GB of RAM (Docker Desktop → Settings → Resources) and keep ~10 GB of disk free for images.
You do **not** need Java, Node.js or Python installed: everything builds inside Docker.

## 2. Get the code

```bash
git clone https://github.com/Ajayrazz/TribalEduAI-SIH26239.git
cd TribalEduAI-SIH26239
```

Until the open pull requests are merged, `main` contains only Phase 1. To see the latest work (login, profiles, schemes), use the newest branch:

```bash
git checkout feat/phase3-schemes
```

After the PRs are merged, simply stay on `main` and run `git pull`.

## 3. Create your local settings (first time only)

```bash
make env
```

This creates a `.env` file with randomly generated local secrets (encryption keys, service tokens) and the **DEMO account password**.
It never overwrites an existing `.env`; it only adds missing keys.

> `.env` is private to your machine and is git-ignored. **Never commit it or share it in chat/screenshots.**

## 4. Start the application

```bash
make up
```

The first run builds all images (5–10 minutes). Later runs start in under a minute. The command waits until every service is healthy.

Check that everything is up:

```bash
make ps       # every service should say "healthy"
make smoke    # optional: 13 automated checks, all should PASS
```

## 5. Open the application

| What | URL | Notes |
|---|---|---|
| **Web application** | http://localhost:3000 | English `/en`, Hindi `/hi` |
| **Test mailbox** (Mailpit) | http://localhost:8026 | All emails (OTP codes, set-up codes) land here; nothing is sent to real inboxes |
| **API documentation** (Swagger UI) | http://localhost:8080/swagger-ui.html | Local development only; disabled in production |
| Platform status page | http://localhost:3000/en/system | Health of database, Redis, storage and AI service |

## 6. DEMO login accounts

**Password:** every DEMO account uses the same password, generated into your `.env`. Show it with:

```bash
grep DEMO_ACCOUNT_PASSWORD .env
```

(The password is different on every machine and is deliberately not written in this file.)

Sign in at http://localhost:3000/en/login with:

| Email | Role | Scope | What you can do today |
|---|---|---|---|
| `applicant.demo@tribaleduai.test` | Applicant (student) | — | Fill in your profile; browse schemes |
| `institute.ranchi.demo@tribaleduai.test` | Institute Nodal Officer (Institution Verifier) | Demo Government Degree College, Ranchi (DEMO) | Sign in; work queue arrives in Phase 7 |
| `district.ranchi.demo@tribaleduai.test` | District Officer | Ranchi district, Jharkhand | Sign in; work queue arrives in Phase 7 |
| `state.jharkhand.demo@tribaleduai.test` | State Officer | Jharkhand | Sign in; work queue arrives in Phase 7 |
| `ministry.demo@tribaleduai.test` | Ministry Scrutiny Officer | All | Sign in; NFST scrutiny arrives later |
| `committee.demo@tribaleduai.test` | Selection Committee Member | All | Sign in; selection arrives in Phase 8 |
| `approver.demo@tribaleduai.test` | Approving Authority | All | Sign in; approvals arrive in Phase 8 |
| `scheme.admin1.demo@tribaleduai.test` | Scheme Administrator #1 | All | Create and submit scheme versions |
| `scheme.admin2.demo@tribaleduai.test` | Scheme Administrator #2 | All | **Review and publish** versions created by admin #1 (dual approval) |
| `fellowship.demo@tribaleduai.test` | Fellowship Administrator | All | Sign in; fellowship module arrives in Phase 8 |
| `grievance.demo@tribaleduai.test` | Grievance Officer | All | Sign in; grievances arrive in Phase 10 |
| `auditor.demo@tribaleduai.test` | Auditor | All | Sign in; audit views arrive later |
| `sysadmin.demo@tribaleduai.test` | System Administrator | All | Create officer accounts, grant/revoke roles, disable users |

Notes:
- After 5 wrong passwords an account is locked for 15 minutes (security feature).
- Too many sign-ins or registrations from one computer in a short time return "Too many requests" — wait a minute (sign-in) or an hour (registration).
- Separation of duties: one person cannot hold conflicting roles (e.g. system admin + scheme admin), so each role has its own account.

## 7. Things to try

### a) Register as a new student (email OTP)
1. Open http://localhost:3000/en/register and create an account with any email ending in `@example.test`.
2. Open the test mailbox http://localhost:8026, open the newest email and copy the 6-digit code.
3. Enter the code, then sign in and complete **My profile**.

### b) Publish the Post-Matric scheme (dual approval)
The Post-Matric Scholarship (ST) configuration was transcribed from the official guideline and is loaded **in review**. The public
**Schemes** page stays empty until a second scheme administrator approves it.
1. Sign in as `scheme.admin2.demo@tribaleduai.test` → **My account** → **Manage schemes**.
2. Open **PMS-ST 2026-27 v1**. Compare the rules, documents and stages with the official PDF in
   [docs/policy-sources/files/](docs/policy-sources/files/) (see [POST-MATRIC-ST.md](docs/policy-sources/POST-MATRIC-ST.md)).
3. If correct: tick the acknowledgement for items marked "needs verification" and click **Approve and publish**.
   If not: write notes and click **Return to draft**.
4. Open http://localhost:3000/en/schemes: the scheme now appears; open it to see each rule with its source and verification badge.

(If you try to approve with `scheme.admin1`, the system refuses: the author cannot approve their own version.)

### c) Create an officer account (system admin)
1. Sign in as `sysadmin.demo@tribaleduai.test` → **Manage users**.
2. Enter an email, pick a role (e.g. Institution Verifier) and its State/District/Institution, then **Create account**.
3. The set-up code arrives in http://localhost:8026; the officer uses **Forgot password** with that code to set a password.

### d) Switch language
Use the language switcher in the header (English / Hindi); the page and any typed query are kept.

## 8. Everyday commands

| Command | What it does |
|---|---|
| `make up` | Build (if changed) and start everything |
| `make down` | Stop everything (**data is kept**) |
| `make ps` | Service status |
| `make logs` | Follow logs (Ctrl+C to exit) |
| `make smoke` | Quick health check of the running stack |
| `make test` | Run all unit/integration tests |
| `make e2e` | Browser end-to-end + accessibility tests |
| `make reset-demo` | ⚠️ **Deletes all local data** and starts a fresh demo (new accounts, scheme back in review) |
| `make help` | List all commands |

After pulling new code, run `make up` again to rebuild the changed services.

## 9. Troubleshooting

| Problem | Fix |
|---|---|
| `Cannot connect to the Docker daemon` | Start Docker Desktop and wait until it says "running" |
| `port is already allocated` | Another program uses that port. Edit `.env` (e.g. `WEB_HOST_PORT=3001`, `API_HOST_PORT=8081`, `MAILPIT_HOST_PORT=8027`) and run `make up` again |
| DEMO login says the email or password is incorrect | Check the password with `grep DEMO_ACCOUNT_PASSWORD .env`; make sure `DEMO_SEED=true` in `.env`; if `.env` was recreated after the first start, run `make reset-demo` |
| "Too many requests" | Rate limit protection: wait 1 minute (sign-in) or 1 hour (registration), or use `make reset-demo` |
| Schemes page is empty | Expected until a scheme is approved — see 7(b) |
| A service is not healthy | `make logs` to see the error; `make down && make up` |
| Changes in the code do not show | `make up` rebuilds changed images; hard-refresh the browser (Cmd/Ctrl+Shift+R) |

More detail per component: [docs/setup/web.md](docs/setup/web.md), [docs/setup/api.md](docs/setup/api.md),
[docs/setup/ai-service.md](docs/setup/ai-service.md), [docs/setup/infra.md](docs/setup/infra.md).
