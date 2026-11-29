# Sequence diagrams

## 1. AI job round trip — IMPLEMENTED (Phase 1; tested by E2E-03 and SMK-10)
```mermaid
sequenceDiagram
    autonumber
    participant B as Browser (Next.js)
    participant API as Core API (Spring Boot)
    participant DB as PostgreSQL
    participant AI as AI service (FastAPI)
    B->>API: POST /api/v1/system/ai-roundtrip (CSRF header)
    API->>DB: INSERT jobs (PENDING) + audit JOB_ENQUEUED (same TX)
    API-->>B: 202 {jobId, PENDING}
    loop every 2 s (dispatcher)
        API->>DB: UPDATE … FOR UPDATE SKIP LOCKED → DISPATCHING
        API->>AI: POST /v1/jobs (X-Service-Token, X-Trace-Id)
        AI-->>API: 202 accepted
        API->>DB: status DISPATCHED
    end
    AI->>AI: process job (PING / stub document)
    AI->>API: POST /internal/ai/jobs/{id}/result (resultId, X-Service-Token)
    API->>DB: INSERT processed_messages (dedupe) · UPDATE jobs SUCCEEDED · audit AI_JOB_RESULT_RECEIVED
    API-->>AI: 200 {applied: true}
    B->>API: GET /api/v1/system/ai-roundtrip/{jobId} (poll)
    API-->>B: {status: SUCCEEDED, result}
    Note over API,AI: AI output is stored as evidence only. No code path changes application or decision state.
```

## 2. Email OTP verification — IMPLEMENTED (Phase 2; tests TC-AUTH-01…04, E2E-08)
```mermaid
sequenceDiagram
    autonumber
    actor U as Applicant
    participant API as Core API
    participant DB as PostgreSQL
    participant R as Redis (rate limits)
    participant M as Email (SMTP)
    U->>API: POST /auth/register {email, password}
    API->>DB: create user (UNVERIFIED), Argon2id hash
    API->>R: check per-email/IP OTP send limit
    API->>API: OTP = CSPRNG 6 digits
    API->>DB: store HMAC(OTP), expires_at = now+10 min, attempts=0
    API->>M: send OTP (template, no other PII)
    U->>API: POST /auth/verify-email {email, otp}
    API->>DB: load latest unconsumed OTP
    alt valid, unexpired, attempts < max
        API->>DB: consumed_at = now, user VERIFIED, audit event
        API-->>U: 200 verified
    else invalid or expired
        API->>DB: attempts += 1 (lock after max)
        API-->>U: 400 generic error (no account enumeration)
    end
```
Implemented values (D-039): TTL 10 min, 5 attempts, 60 s resend cooldown, 5 codes per hour, single use, HMAC-SHA256 storage.

## 3. Application verification with a deficiency — DESIGN (M2)
```mermaid
sequenceDiagram
    autonumber
    actor S as Applicant
    participant API as Core API
    actor INO as Institute officer
    actor DO as District officer
    actor AA as Approving authority
    S->>API: submit (Idempotency-Key)
    API->>API: snapshot + official eligibility (pinned rules) → stage INSTITUTE
    INO->>API: mark DEFECTIVE (reason, due date)
    API-->>S: deficiency notification
    S->>API: upload corrected document (new version)
    API->>API: RESUBMITTED → back to INSTITUTE stage
    INO->>API: VERIFY → forward
    DO->>API: VERIFY → forward (STATE stage …)
    AA->>API: APPROVE (reason code, explanation, confirm)
    API-->>S: status Approved
    Note over API: every transition guarded (role, scope, state, rowVersion) and audited
```
