-- Phase 3: scheme catalogue and immutable, dual-approved scheme versions (FR-SCH-01/02/03, R§6.9, D-028, D-049).
-- One version row holds the whole configuration (metadata, form schema, document checklist, workflow stages, rule set) as
-- validated JSONB sections; a published version can never change (trigger), so every application can be pinned to it.

CREATE TABLE schemes (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code             VARCHAR(40)  NOT NULL UNIQUE CHECK (code ~ '^[A-Z0-9][A-Z0-9_-]{1,39}$'),
    name_en          VARCHAR(200) NOT NULL,
    name_hi          VARCHAR(200) NOT NULL,
    description_en   TEXT         NOT NULL,
    description_hi   TEXT         NOT NULL,
    category         VARCHAR(20)  NOT NULL CHECK (category IN ('SCHOLARSHIP', 'FELLOWSHIP')),
    administered_by  VARCHAR(20)  NOT NULL CHECK (administered_by IN ('STATE', 'MINISTRY')),
    owner_department VARCHAR(200) NOT NULL,
    is_demo          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_by       UUID         REFERENCES users (id),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE scheme_versions (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    scheme_id             UUID         NOT NULL REFERENCES schemes (id),
    academic_year         CHAR(7)      NOT NULL CHECK (academic_year ~ '^20[0-9]{2}-[0-9]{2}$'),
    version_no            INTEGER      NOT NULL CHECK (version_no > 0),
    status                VARCHAR(20)  NOT NULL CHECK (status IN ('DRAFT', 'IN_REVIEW', 'PUBLISHED', 'RETIRED')),
    opens_on              DATE,
    closes_on             DATE,
    source_ref            VARCHAR(40),              -- policy register id, e.g. SRC-001
    source_uri            TEXT,
    source_checksum       CHAR(64)     CHECK (source_checksum ~ '^[0-9a-f]{64}$'),
    config_json           JSONB        NOT NULL DEFAULT '{}'::jsonb,   -- summary, benefits, links (EN/HI)
    form_schema           JSONB        NOT NULL DEFAULT '{"sections": []}'::jsonb,
    document_requirements JSONB        NOT NULL DEFAULT '[]'::jsonb,
    workflow_stages       JSONB        NOT NULL DEFAULT '[]'::jsonb,   -- Conflict 5/6: per-scheme stages, canReject
    rules_json            JSONB        NOT NULL DEFAULT '{"dslVersion": "1.0", "params": {}, "rules": []}'::jsonb,
    rules_hash            CHAR(64),
    content_hash          CHAR(64),
    is_demo               BOOLEAN      NOT NULL DEFAULT TRUE,
    created_by            UUID         REFERENCES users (id),
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    submitted_by          UUID         REFERENCES users (id),
    submitted_at          TIMESTAMPTZ,
    approved_by           UUID         REFERENCES users (id),
    published_at          TIMESTAMPTZ,
    retired_at            TIMESTAMPTZ,
    row_version           BIGINT       NOT NULL DEFAULT 0,
    UNIQUE (scheme_id, academic_year, version_no),
    CHECK (opens_on IS NULL OR closes_on IS NULL OR opens_on <= closes_on),
    -- Dual approval: the approver can be neither the author nor the submitter.
    CHECK (approved_by IS NULL OR (approved_by IS DISTINCT FROM submitted_by AND approved_by IS DISTINCT FROM created_by)),
    CHECK (status <> 'PUBLISHED' OR (approved_by IS NOT NULL AND published_at IS NOT NULL AND content_hash IS NOT NULL))
);
-- At most one live version per scheme and academic year.
CREATE UNIQUE INDEX uq_scheme_versions_one_published ON scheme_versions (scheme_id, academic_year) WHERE status = 'PUBLISHED';
CREATE INDEX idx_scheme_versions_status ON scheme_versions (status, academic_year);

CREATE FUNCTION scheme_versions_guard() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        IF OLD.status IN ('PUBLISHED', 'RETIRED') THEN
            RAISE EXCEPTION 'published scheme versions cannot be deleted';
        END IF;
        RETURN OLD;
    END IF;
    IF OLD.status IN ('PUBLISHED', 'RETIRED') THEN
        -- Only PUBLISHED -> RETIRED is allowed, and nothing else may change.
        IF NOT (OLD.status = 'PUBLISHED' AND NEW.status = 'RETIRED')
           OR (NEW.config_json, NEW.form_schema, NEW.document_requirements, NEW.workflow_stages, NEW.rules_json, NEW.rules_hash,
               NEW.content_hash, NEW.opens_on, NEW.closes_on, NEW.source_ref, NEW.source_uri, NEW.source_checksum,
               NEW.academic_year, NEW.version_no, NEW.scheme_id, NEW.approved_by, NEW.published_at, NEW.submitted_by)
              IS DISTINCT FROM
              (OLD.config_json, OLD.form_schema, OLD.document_requirements, OLD.workflow_stages, OLD.rules_json, OLD.rules_hash,
               OLD.content_hash, OLD.opens_on, OLD.closes_on, OLD.source_ref, OLD.source_uri, OLD.source_checksum,
               OLD.academic_year, OLD.version_no, OLD.scheme_id, OLD.approved_by, OLD.published_at, OLD.submitted_by) THEN
            RAISE EXCEPTION 'published scheme versions are immutable (create a new version instead)';
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_scheme_versions_guard
    BEFORE UPDATE OR DELETE ON scheme_versions
    FOR EACH ROW EXECUTE FUNCTION scheme_versions_guard();

-- Human-readable review trail shown in the admin UI (the audit log remains the tamper-evident record).
CREATE TABLE scheme_version_reviews (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version_id UUID        NOT NULL REFERENCES scheme_versions (id),
    action     VARCHAR(20) NOT NULL CHECK (action IN ('CREATED', 'SUBMITTED', 'RETURNED', 'PUBLISHED', 'RETIRED')),
    actor_id   UUID        REFERENCES users (id),
    notes      TEXT,
    acted_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_scheme_version_reviews ON scheme_version_reviews (version_id, acted_at);
