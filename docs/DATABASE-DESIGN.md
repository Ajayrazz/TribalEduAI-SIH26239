# 04 — Database design
Source: R§4, with the prompt's extra entities added (D-011).

## Principles (R§4.1)
PostgreSQL is authoritative · UUID PKs · `TIMESTAMPTZ` in UTC · money as integer minor units plus an ISO currency · PII separate from reporting views ·
immutable versions for policy, documents and decisions · no raw Aadhaar · retention follows the approved schedule (OD-06).

## Migration convention
`apps/api/src/main/resources/db/migration/V<yyyyMMddHHmmss>__<module>_<description>.sql`. Timestamps avoid cross-branch collisions.
Merged migrations are immutable. Hibernate runs with `ddl-auto: validate`; Flyway owns the schema.

## Implemented (Phase 1)
| Table | Purpose | Notes |
|---|---|---|
| `audit_events` | append-only audit log (FR-AUD-01) | `seq` identity; `prev_hash` → `row_hash` SHA-256 chain; triggers block UPDATE, DELETE and TRUNCATE; chain appends serialised with an advisory lock |
| `jobs` | outbox for async AI work | statuses PENDING → DISPATCHING → DISPATCHED → SUCCEEDED/FAILED, or DEAD; partial indexes on due and dispatched rows |
| `processed_messages` | idempotent consumers | PK (consumer, message_id) |
Extensions: `pgcrypto`, `vector`.

## Implemented (Phase 2, migration V20261128160000)
`states`, `districts`, `institutions` (category CHECK per SRC-001 §3.2(f), `empanelled`, `is_demo`) · `users` (status, lockout, locale, `row_version`) ·
`roles` (12 codes + allowed scope types) · `user_roles` (scope_type/scope_id with consistency CHECK; unique per grant) · `email_otps` (HMAC only, expiry, attempts, single use) ·
`applicant_profiles` (AES-GCM DOB `bytea`; IFSC/last-4 CHECKs; income in paise; Aadhaar declaration boolean; `row_version`) · `applicant_profile_history` (field names only).
Generated ER: [diagrams/er-current.md](diagrams/er-current.md).

## Implemented (Phase 3, migration V20261129100000)
`schemes` (code, EN/HI names and descriptions, category, administered_by, `is_demo`) · `scheme_versions` (academic year, version number, status
DRAFT/IN_REVIEW/PUBLISHED/RETIRED, dates, source ref/URI/SHA-256, JSONB sections `config_json`, `form_schema`, `document_requirements`,
`workflow_stages`, `rules_json`, `rules_hash`, `content_hash`, creator/submitter/approver, `row_version`) · `scheme_version_reviews` (human-readable trail).
Constraints: approver ≠ creator and ≠ submitter (CHECK); PUBLISHED needs approver, timestamp and content hash (CHECK); one PUBLISHED version per scheme
and year (partial unique index); trigger `scheme_versions_guard` blocks any change to PUBLISHED/RETIRED rows except PUBLISHED → RETIRED, and blocks deletes.
The report's separate `form_schemas`, `document_requirements`, `eligibility_rule_sets` and `scheme_version_approvals` are folded into the version row and
the review table (D-049); `guideline_documents` remain in docs/policy-sources (SOURCE-REGISTER) for now.

## Planned tables by phase
| Phase | Tables (report names first; prompt additions *italic*) |
|---|---|
| 2 | users, roles, *permissions*, *role_permissions*, user_roles(scope_type, scope_id), applicant_profiles, *applicant_profile_history*, *states*, *districts*, *institutions*, *login_events* |
| 3 | schemes, scheme_versions, form_schemas, document_requirements, eligibility_rule_sets, *scheme_version_approvals*, guideline_documents |
| 4 | applications, *application_snapshots*, application_documents, *idempotency_keys* |
| 5 | document_ai_results, document_review_values |
| 6 | eligibility_evaluations |
| 7 | workflow_events, review_assignments, deficiencies, *deficiency_responses*, *verification_records* |
| 8 | *committee_assessments*, decisions, awards, fellowship_milestones, *progress_reports*, payment_status_records |
| 9 | guideline_chunks (vector) |
| 10 | notifications, *notification_templates*, grievances, *grievance_events* |

Column-level definitions follow R§4.3 and the representative DDL in R§4.4. Each phase's migration is reviewed against them.

## Name mapping: master prompt → report (D-011)
scholarship_schemes→schemes · eligibility_rules→eligibility_rule_sets · document_extractions→document_ai_results ·
document_reviews→document_review_values · workflow_transitions→workflow_events · selection_records→committee_assessments + decisions ·
scholarship_awards→awards · fellowship_records→awards + fellowship_milestones · audit_logs→audit_events ·
knowledge_documents/chunks→guideline_documents/chunks · application_versions→application_snapshots.

## Integrity and retention (R§4.5)
Foreign keys and CHECK constraints · optimistic locking · unique application number, scheme version and document version · file SHA-256 used for
integrity, not as proof of authenticity · the audit write path is separate · encrypted backups with restore drills (Phase 11).
