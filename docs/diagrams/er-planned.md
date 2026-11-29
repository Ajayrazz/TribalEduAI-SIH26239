# ER diagram — planned model (DESIGN, not yet migrated)

> **Status: PLANNED.** These tables follow docs/DATABASE-DESIGN.md and the report R§4.3. Implemented so far (Phases 1–2): audit_events, jobs, processed_messages, states, districts, institutions, users, roles, user_roles, email_otps, applicant_profiles, applicant_profile_history
> (see the generated [er-current.md](er-current.md)). Each table moves to the generated diagram when its Flyway migration is merged.
> Key columns only. Full columns are listed in R§4.3 and are reviewed in each phase's migration PR.

```mermaid
erDiagram
    users ||--o| applicant_profiles : "has"
    users ||--o{ user_roles : "granted"
    roles ||--o{ user_roles : "assigned in"
    states ||--o{ districts : "contains"
    districts ||--o{ institutions : "located in"
    institutions ||--o{ applicant_profiles : "enrolled at"

    schemes ||--o{ scheme_versions : "versioned as"
    scheme_versions ||--o{ form_schemas : "defines"
    scheme_versions ||--o{ document_requirements : "requires"
    scheme_versions ||--|| eligibility_rule_sets : "evaluated by"
    scheme_versions ||--o{ guideline_documents : "sourced from"
    guideline_documents ||--o{ guideline_chunks : "chunked into"

    applicant_profiles ||--o{ applications : "submits"
    scheme_versions ||--o{ applications : "pins"
    applications ||--o{ application_snapshots : "snapshotted"
    applications ||--o{ application_documents : "attaches"
    application_documents ||--o{ document_ai_results : "machine output"
    application_documents ||--o{ document_review_values : "human review"
    applications ||--o{ eligibility_evaluations : "evaluated"
    eligibility_rule_sets ||--o{ eligibility_evaluations : "uses"
    applications ||--o{ workflow_events : "transitions"
    applications ||--o{ review_assignments : "assigned"
    applications ||--o{ verification_records : "verified at stage"
    applications ||--o{ deficiencies : "raises"
    deficiencies ||--o{ deficiency_responses : "answered by"
    applications ||--o{ integrity_flags : "flagged"
    applications ||--o{ committee_assessments : "assessed"
    applications ||--o{ decisions : "decided"
    applications ||--o| awards : "awarded"
    awards ||--o{ fellowship_milestones : "tracks"
    awards ||--o{ progress_reports : "reports"
    awards ||--o{ payment_status_records : "status ledger"
    users ||--o{ notifications : "receives"
    applicant_profiles ||--o{ grievances : "raises"
    grievances ||--o{ grievance_events : "history"
    users ||--o{ email_otps : "verifies with"

    users {
        uuid id PK
        varchar email_norm UK
        varchar password_hash
        varchar status
        timestamptz email_verified_at
    }
    email_otps {
        uuid id PK
        uuid user_id FK
        char otp_hash
        timestamptz expires_at
        int attempts
        timestamptz consumed_at
    }
    user_roles {
        uuid user_id FK
        uuid role_id FK
        varchar scope_type
        uuid scope_id
    }
    applicant_profiles {
        uuid id PK
        uuid user_id FK
        uuid institution_id FK
        bytea dob_ciphertext
        varchar bank_ifsc
        char bank_last4
        bigint row_version
    }
    scheme_versions {
        uuid id PK
        uuid scheme_id FK
        varchar academic_year
        int version_no
        varchar status
        text source_uri
        char source_checksum
        jsonb config_json
    }
    eligibility_rule_sets {
        uuid id PK
        uuid scheme_version_id FK
        varchar dsl_version
        jsonb rules_json
        char compiled_hash
    }
    applications {
        uuid id PK
        varchar application_no UK
        uuid applicant_id FK
        uuid scheme_version_id FK
        varchar status
        varchar current_stage
        jsonb form_data
        bigint row_version
    }
    application_documents {
        uuid id PK
        uuid application_id FK
        varchar doc_type
        char sha256
        int version_no
        varchar scan_status
        uuid supersedes_id FK
    }
    eligibility_evaluations {
        uuid id PK
        uuid application_id FK
        uuid rule_set_id FK
        varchar kind
        varchar outcome
        jsonb input_snapshot
        jsonb result_json
    }
    integrity_flags {
        uuid id PK
        uuid application_id FK
        varchar flag_type
        jsonb evidence
        varchar disposition
        uuid reviewed_by FK
    }
    decisions {
        uuid id PK
        uuid application_id FK
        varchar decision_type
        varchar reason_code
        text explanation
        uuid authority_id FK
    }
```

**Notes:**
- `applicant_profiles.bank_last4` / `bank_ifsc` assume the "simpler alternative" for Conflict 3 (pending approval).
- `email_otps` follows the approved OTP design: hashed, expiring, attempt-limited, single-use.
- `integrity_flags` belongs to the new integrity module (CAP-18). It holds no bank comparison fields (team decision).
