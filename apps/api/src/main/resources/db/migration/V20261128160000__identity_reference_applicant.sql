-- Phase 2: identity, scoped roles, email OTPs, reference data, applicant profiles.
-- Decisions: Conflicts 1–3 (12 scoped roles, admin split, bank IFSC + last 4 only), C-10 (Aadhaar declaration only), D-014 (sessions in Redis).

-- ---------------------------------------------------------------------------
-- Reference data (states / districts / institutions). Demo rows are flagged is_demo.
-- ---------------------------------------------------------------------------
CREATE TABLE states (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code       VARCHAR(10)  NOT NULL UNIQUE,
    name       VARCHAR(120) NOT NULL,
    is_demo    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE districts (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    state_id   UUID         NOT NULL REFERENCES states (id),
    code       VARCHAR(10)  NOT NULL,
    name       VARCHAR(120) NOT NULL,
    is_demo    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (state_id, code)
);
CREATE INDEX idx_districts_state ON districts (state_id);

-- Categories follow the eligible-institution list of the Post-Matric guideline (SRC-001 §3.2(f)).
CREATE TABLE institutions (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(20)  NOT NULL UNIQUE,
    name        VARCHAR(200) NOT NULL,
    category    VARCHAR(40)  NOT NULL CHECK (category IN (
                    'GOVERNMENT', 'NATIONAL_IMPORTANCE', 'UGC_UNIVERSITY_COLLEGE', 'DEEMED_UNIVERSITY',
                    'PRIVATE_UNIVERSITY_ACCREDITED', 'PRIVATE_PROFESSIONAL', 'SCHOOL_XI_XII', 'DIPLOMA',
                    'VOCATIONAL_NCVT', 'REGULATOR_APPROVED')),
    district_id UUID         NOT NULL REFERENCES districts (id),
    empanelled  BOOLEAN      NOT NULL DEFAULT FALSE,
    is_demo     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_institutions_district ON institutions (district_id);

-- ---------------------------------------------------------------------------
-- Identity
-- ---------------------------------------------------------------------------
CREATE TABLE users (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email_norm          VARCHAR(254) NOT NULL UNIQUE,
    password_hash       VARCHAR(255),
    status              VARCHAR(30)  NOT NULL CHECK (status IN ('PENDING_VERIFICATION', 'ACTIVE', 'DISABLED')),
    email_verified_at   TIMESTAMPTZ,
    preferred_locale    VARCHAR(5)   NOT NULL DEFAULT 'en' CHECK (preferred_locale IN ('en', 'hi')),
    failed_login_count  INTEGER      NOT NULL DEFAULT 0 CHECK (failed_login_count >= 0),
    locked_until        TIMESTAMPTZ,
    is_demo             BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    row_version         BIGINT       NOT NULL DEFAULT 0
);

CREATE TABLE roles (
    code        VARCHAR(40) PRIMARY KEY,
    name        VARCHAR(80) NOT NULL,
    scope_types VARCHAR(80) NOT NULL  -- comma-separated allowed scope types
);
INSERT INTO roles (code, name, scope_types) VALUES
    ('APPLICANT',                  'Applicant / student',            'GLOBAL'),
    ('INSTITUTION_VERIFIER',       'Institute verification officer', 'INSTITUTION'),
    ('DISTRICT_OFFICER',           'District officer',               'DISTRICT'),
    ('STATE_OFFICER',              'State officer',                  'STATE'),
    ('MINISTRY_SCRUTINY_OFFICER',  'Ministry scrutiny officer',      'GLOBAL,SCHEME'),
    ('SELECTION_COMMITTEE_MEMBER', 'Selection committee member',     'GLOBAL,SCHEME'),
    ('APPROVING_AUTHORITY',        'Approving authority',            'GLOBAL,SCHEME'),
    ('SCHEME_ADMIN',               'Scheme administrator',           'GLOBAL'),
    ('FELLOWSHIP_ADMIN',           'Fellowship administrator',       'GLOBAL,SCHEME'),
    ('GRIEVANCE_OFFICER',          'Grievance officer',              'GLOBAL,STATE,SCHEME'),
    ('AUDITOR',                    'Auditor (read-only)',            'GLOBAL'),
    ('SYSTEM_ADMIN',               'System administrator',           'GLOBAL');

CREATE TABLE user_roles (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL REFERENCES users (id),
    role_code  VARCHAR(40) NOT NULL REFERENCES roles (code),
    scope_type VARCHAR(20) NOT NULL CHECK (scope_type IN ('GLOBAL', 'STATE', 'DISTRICT', 'INSTITUTION', 'SCHEME')),
    scope_id   UUID,
    granted_by UUID        REFERENCES users (id),
    granted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK ((scope_type = 'GLOBAL') = (scope_id IS NULL))
);
CREATE UNIQUE INDEX uq_user_roles_grant
    ON user_roles (user_id, role_code, scope_type, COALESCE(scope_id, '00000000-0000-0000-0000-000000000000'::uuid));
CREATE INDEX idx_user_roles_user ON user_roles (user_id);

-- One-time codes are stored only as keyed hashes; single use; expiring; attempt-limited.
CREATE TABLE email_otps (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID        NOT NULL REFERENCES users (id),
    purpose      VARCHAR(30) NOT NULL CHECK (purpose IN ('EMAIL_VERIFICATION', 'PASSWORD_RESET')),
    otp_hash     CHAR(64)    NOT NULL,
    expires_at   TIMESTAMPTZ NOT NULL,
    attempts     INTEGER     NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    max_attempts INTEGER     NOT NULL CHECK (max_attempts > 0),
    consumed_at  TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_email_otps_lookup ON email_otps (user_id, purpose, created_at DESC);

-- ---------------------------------------------------------------------------
-- Applicant profile (common fields only; scheme-specific data lives in application form data).
-- date_of_birth is encrypted at application level (AES-GCM). No Aadhaar number (C-10). Bank: IFSC + last 4 only (Conflict 3).
-- ---------------------------------------------------------------------------
CREATE TABLE applicant_profiles (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                  UUID         NOT NULL UNIQUE REFERENCES users (id),
    full_name                VARCHAR(150),
    date_of_birth_enc        BYTEA,
    gender                   VARCHAR(20)  CHECK (gender IN ('FEMALE', 'MALE', 'TRANSGENDER', 'PREFER_NOT_TO_SAY')),
    mobile                   VARCHAR(15),
    address_line             VARCHAR(300),
    pin_code                 CHAR(6)      CHECK (pin_code ~ '^[1-9][0-9]{5}$'),
    state_id                 UUID         REFERENCES states (id),
    district_id              UUID         REFERENCES districts (id),
    st_community             VARCHAR(120),
    is_pvtg                  BOOLEAN,
    has_disability           BOOLEAN,
    institution_id           UUID         REFERENCES institutions (id),
    course_level             VARCHAR(20)  CHECK (course_level IN ('CLASS_XI_XII', 'ITI_VOCATIONAL', 'DIPLOMA', 'UG', 'PG', 'MPHIL', 'PHD')),
    course_name              VARCHAR(150),
    current_year_of_study    SMALLINT     CHECK (current_year_of_study BETWEEN 1 AND 7),
    last_exam_percentage     NUMERIC(5,2) CHECK (last_exam_percentage BETWEEN 0 AND 100),
    annual_family_income_minor BIGINT     CHECK (annual_family_income_minor >= 0),
    bank_ifsc                CHAR(11)     CHECK (bank_ifsc ~ '^[A-Z]{4}0[A-Z0-9]{6}$'),
    bank_account_last4       CHAR(4)      CHECK (bank_account_last4 ~ '^[0-9]{4}$'),
    bank_holder_is_applicant BOOLEAN,
    aadhaar_seeded_declared  BOOLEAN,
    is_demo                  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at               TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at               TIMESTAMPTZ  NOT NULL DEFAULT now(),
    row_version              BIGINT       NOT NULL DEFAULT 0
);

-- Edit history records WHICH fields changed and who changed them, never the values (data minimisation).
CREATE TABLE applicant_profile_history (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    profile_id     UUID        NOT NULL REFERENCES applicant_profiles (id),
    row_version    BIGINT      NOT NULL,
    changed_fields TEXT[]      NOT NULL,
    changed_by     UUID        NOT NULL REFERENCES users (id),
    changed_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_profile_history_profile ON applicant_profile_history (profile_id, changed_at DESC);
