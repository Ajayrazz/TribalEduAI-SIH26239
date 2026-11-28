-- TribalEduAI baseline (Phase 1).
-- Versioning convention: V<yyyyMMddHHmmss>__<module>_<description>.sql (see docs/DATABASE-DESIGN.md).

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS vector;

-- ---------------------------------------------------------------------------
-- audit_events: append-only, hash-chained (R§4.3, R§8.8, D-023)
-- ---------------------------------------------------------------------------
CREATE TABLE audit_events (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    seq            BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
    actor_id       UUID,
    actor_type     VARCHAR(20)  NOT NULL CHECK (actor_type IN ('USER', 'SERVICE', 'SYSTEM')),
    action         VARCHAR(80)  NOT NULL,
    resource_type  VARCHAR(60)  NOT NULL,
    resource_id    VARCHAR(80),
    reason         TEXT,
    before_hash    CHAR(64),
    after_hash     CHAR(64),
    ip_hash        CHAR(64),
    correlation_id VARCHAR(64),
    occurred_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    prev_hash      CHAR(64)     NOT NULL,
    row_hash       CHAR(64)     NOT NULL UNIQUE
);
CREATE INDEX idx_audit_resource ON audit_events (resource_type, resource_id, occurred_at DESC);
CREATE INDEX idx_audit_actor ON audit_events (actor_id, occurred_at DESC);

CREATE FUNCTION audit_events_block_mutation() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'audit_events is append-only (% not permitted)', TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_events_no_update
    BEFORE UPDATE OR DELETE ON audit_events
    FOR EACH ROW EXECUTE FUNCTION audit_events_block_mutation();
CREATE TRIGGER trg_audit_events_no_truncate
    BEFORE TRUNCATE ON audit_events
    FOR EACH STATEMENT EXECUTE FUNCTION audit_events_block_mutation();

-- ---------------------------------------------------------------------------
-- jobs: transactional outbox for asynchronous work sent to the AI service (D-013r)
-- ---------------------------------------------------------------------------
CREATE TABLE jobs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_type        VARCHAR(40)  NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
                    CHECK (status IN ('PENDING', 'DISPATCHING', 'DISPATCHED', 'SUCCEEDED', 'FAILED', 'DEAD')),
    payload         JSONB        NOT NULL DEFAULT '{}'::jsonb,
    result          JSONB,
    attempts        INTEGER      NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    max_attempts    INTEGER      NOT NULL DEFAULT 5 CHECK (max_attempts > 0),
    next_attempt_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    dispatched_at   TIMESTAMPTZ,
    completed_at    TIMESTAMPTZ,
    last_error      TEXT,
    correlation_id  VARCHAR(64),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_jobs_due ON jobs (next_attempt_at) WHERE status = 'PENDING';
CREATE INDEX idx_jobs_dispatched ON jobs (dispatched_at) WHERE status = 'DISPATCHED';

-- ---------------------------------------------------------------------------
-- processed_messages: idempotent consumers / callbacks (R§3.7)
-- ---------------------------------------------------------------------------
CREATE TABLE processed_messages (
    message_id   VARCHAR(100) NOT NULL,
    consumer     VARCHAR(60)  NOT NULL,
    processed_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (consumer, message_id)
);
