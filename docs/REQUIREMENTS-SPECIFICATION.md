# 02 — Requirements specification
Source: R§2. MUST/SHOULD/MAY as in the report. P0 = MVP, P1 = pilot, P2 = later. Status: ✅ / 🟡 / ⏳ (phase).

## Functional requirements
| ID | Requirement | Pri | Phase | Status |
|---|---|---|---|---|
| FR-AUTH-01 | Register and sign in with an approved mechanism | P0 | 2 | ✅ email + OTP, Argon2id (Phase 2) |
| FR-AUTH-02 | Role- and resource-level authorisation (no IDOR) | P0 | 2 | 🟡 roles + scope + SoD + audit; per-application checks with Phase 4/7 |
| FR-AUTH-03 | MFA/SSO for privileged users | P1 | 2 | ⏳ |
| FR-AUTH-04 | Revoke sessions and refresh tokens | P0 | 2 | ✅ indexed Redis sessions revoked on reset/disable/role change |
| FR-PROF-01 | Minimum applicant profile fields, audited changes | P0 | 2 | ✅ (Phase 2) |
| FR-SCH-01 | Publish catalogue with year, dates, rules and source | P0 | 3 | ✅ public catalogue + detail (Phase 3) |
| FR-SCH-02 | Version and freeze scheme configuration | P0 | 3 | ✅ dual approval, DB-enforced immutability, content hash (Phase 3) |
| FR-APP-01..03 | Drafts, validation, duplicate-submit protection | P0 | 4 | ⏳ |
| FR-DOC-01..02 | Allowed types and limits, malware scan, versioned replacement | P0 | 4 | 🟡 private storage + ClamAV profile |
| FR-AI-01 | Classify and extract with confidence, evidence and model version | P0 | 5 | 🟡 contract + stub |
| FR-AI-02 | Anomalies create review tasks, never decisions | P0 | 5 | 🟡 enforced by design (jobs store evidence only) |
| FR-ELG-01..02 | Pinned, explainable evaluation; PASS/FAIL/NEEDS_REVIEW | P0 | 6 | ⏳ |
| FR-WF-01..03 | Scrutiny and deficiency loop, committee and authorised decision, legal transitions | P0 | 7–8 | ⏳ |
| FR-NOT-01 | Configured notifications with delivery log | P1 | 10 | ⏳ (Mailpit ready) |
| FR-GRV-01 | Grievance ticket lifecycle | P1 | 10 | ⏳ |
| FR-FEL-01 | Award, continuation, milestones, payment status | P1 | 8 | ⏳ |
| FR-REP-01 | Aggregate dashboards with masking | P1 | 10 | ⏳ |
| FR-AUD-01 | Append-only audit log | P0 | 1 | ✅ hash-chained, trigger-protected |
| FR-RAG-01 | Cited FAQ answers that abstain when unsupported | P1 | 9 | 🟡 provider interface + retrieval-only abstention |
| FR-INT-01 | Integration adapters with retry and status | P2 | — | ⏳ |

## Non-functional requirements (R§2.3)
| ID | Status |
|---|---|
| NFR-SEC-01 security headers, least privilege, dependency scanning | 🟡 headers, Dependabot, gitleaks |
| NFR-SEC-02 privacy | ⏳ data inventory in Phase 2 |
| NFR-PERF-01 p95 < 2.5 s reads, async AI | 🟡 AI is async via outbox |
| NFR-SCALE-01 stateless API, queue-backed AI, object storage | ✅ SKIP LOCKED dispatch is safe across replicas |
| NFR-REL-01 retry-safe jobs, idempotency | ✅ retries/backoff/dead-letter, idempotent callbacks |
| NFR-OBS-01 correlation IDs | 🟡 trace IDs end to end; metrics in Phase 11 |
| NFR-ACC-01 GIGW 3.0 / WCAG 2.1 AA | 🟡 axe checks in CI, skip link, focus styles |
| NFR-I18N-01 localisation | 🟡 en/hi routing with key-parity test |
| NFR-MAINT-01 modular boundaries, tests, migrations | ✅ |
| NFR-PORT-01 containers, env config, no secrets | ✅ |

## Business rules (R§2.4)
These are binding on every phase: applications are pinned to a scheme version; missing facts give NEEDS_REVIEW; AI confidence is not a score;
only authorised officers decide, always with a reason code and an explanation; applicants see only their own records; corrected documents create
new versions; payment is a status ledger only.

## Acceptance scenarios (R§2.5)
Draft recovery · policy pinning · low OCR confidence → review · unknown fact → NEEDS_REVIEW · IDOR → 403/404 + security event ·
deficiency response keeps history · non-approver decision denied · duplicate submit returns the existing result.
Each scenario becomes an automated test in the phase that implements it.
