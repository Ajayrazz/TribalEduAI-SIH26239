# 08 — Security and privacy
Source: R§8. A baseline, not a legal opinion or a certification.

## Threat model (R§8.2) with mitigation status
| Threat | Mitigation | Status |
|---|---|---|
| Account takeover | MFA for privileged roles, rate limits, secure recovery | ⏳ Phase 2 |
| Broken object authorisation | scope-aware policy checks + IDOR test suite | ⏳ Phase 2 (default-deny ✅) |
| Malicious upload | quarantine, magic bytes, ClamAV, limits, isolated workers | ⏳ Phase 4 (ClamAV ready) |
| Prompt injection | documents treated as data; no tool authority; output validation | 🟡 prompt policy; Phase 9 tests |
| SSRF via callbacks | AI service only calls the configured API callback URL | ✅ |
| Data exfiltration / insider misuse | scoped roles, export audit, masking | ⏳ |
| Policy tampering | immutable published versions, dual approval, checksums | ⏳ Phase 3 |
| Audit tampering | hash chain + DB triggers blocking UPDATE, DELETE, TRUNCATE | ✅ |
| Supply chain | pinned deps (lockfiles, pip-compile), Dependabot, gitleaks, image pins | 🟡 SBOM and image scan in Phase 11 |
| Ransomware / data loss | encrypted backups, restore drills | ⏳ Phase 11 |

## Identity and access (R§8.3)
Spring Security with Argon2id hashing; server-side sessions in Redis (D-014); MFA for privileged roles; RBAC plus scope (institution,
district, state, scheme, assignment); separation of system admin, policy approval and decisions (Conflict 2, pending approval).

## Data classification (R§8.4)
Public (published guidelines) · Internal · Confidential (review notes) · Sensitive personal (DOB, income, certificates, bank proof) ·
Secrets. Sensitive fields: application-level encryption and masking from Phase 2. Bank details: pending Conflict 3.

## Secrets (R§8.5)
`.env` is local only and git-ignored; `make env` generates random local secrets; gitleaks runs in CI; production uses a secrets manager.
Service tokens are compared in constant time and must be at least 16 characters (startup fails otherwise).

## Privacy and legal (R§8.6)
DPDP Act 2023 and DPDP Rules 2025 applicability must be confirmed with counsel before any real data. No Aadhaar storage; Aadhaar is not assumed mandatory.
DigiLocker, NSP, DBT and issuer integrations need formal authorisation; until then they are mocks labelled DEMO.

## File controls (R§8.7)
Phase 4: extension and MIME allow-list with magic-byte validation, size and page limits, quarantine, server-generated keys, no execution of
embedded content, isolated processing, SHA-256 checksums, `Content-Disposition: attachment`.

## Audit and monitoring (R§8.8)
Audited so far: job enqueue and AI result receipt. From Phase 2: login, file access, role changes, publishing, evaluations, deficiencies,
decisions and exports. Alerts and incident playbooks come in Phase 11.

## Security headers in place
API: `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`, no stack traces.
Web: nosniff, DENY framing, strict referrer policy, Permissions-Policy, no `x-powered-by`. CSP arrives with the authenticated UI (Phase 2).
