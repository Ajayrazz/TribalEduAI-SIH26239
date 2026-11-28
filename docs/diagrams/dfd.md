# Data-flow diagrams (DFD)

> Notation, using Yourdon–DeMarco conventions rendered in Mermaid: **external entities** are rectangles, **processes** are rounded nodes numbered P1…,
> **data stores** are cylinders D1…, and arrows are labelled data flows. Status: Level 0 and the P5 path in Level 2 are partly implemented (the job outbox and AI callback exist);
> everything else is DESIGN.

## Level 0 — context diagram
```mermaid
flowchart LR
    APP["Applicant"]
    OFF["Verification officers<br/>(institute / district / state / ministry)"]
    COM["Selection committee & approving authority"]
    ADM["Scheme administrator"]
    MAIL["Email / SMS provider<br/>(SMS: DEMO stub)"]
    LLM["LLM provider (Gemini)"]
    SYS(("0<br/>TribalEduAI"))
    APP -- "registration, profile, application, documents, deficiency responses, questions" --> SYS
    SYS -- "status, deficiencies, receipts, cited answers" --> APP
    OFF -- "verification actions, remarks, field corrections" --> SYS
    SYS -- "work queue, documents, extracted fields, flags, eligibility trace" --> OFF
    COM -- "assessments, official decisions" --> SYS
    SYS -- "eligible list, merit support" --> COM
    ADM -- "scheme versions, rules with sources, approved guidelines" --> SYS
    SYS -- "dashboards, reports" --> ADM
    SYS -- "notifications" --> MAIL
    SYS -- "question + retrieved approved passages (no PII)" --> LLM
    LLM -- "draft answer" --> SYS
```

## Level 1 — main processes
```mermaid
flowchart TB
    APP["Applicant"]
    OFF["Officers"]
    COM["Committee / authority"]
    ADM["Scheme admin"]
    P1(("P1<br/>Identity & profile"))
    P2(("P2<br/>Scheme configuration"))
    P3(("P3<br/>Application & submission"))
    P4(("P4<br/>Document intake"))
    P5(("P5<br/>AI document processing"))
    P6(("P6<br/>Eligibility evaluation"))
    P7(("P7<br/>Scrutiny workflow"))
    P8(("P8<br/>Selection & decision"))
    P9(("P9<br/>Notification"))
    P10(("P10<br/>Assistant (RAG)"))
    D1[("D1 Users & profiles")]
    D2[("D2 Scheme versions & rules")]
    D3[("D3 Applications & snapshots")]
    D4[("D4 Document store (private S3)")]
    D5[("D5 AI results & review values")]
    D6[("D6 Evaluations")]
    D7[("D7 Workflow events & decisions")]
    D8[("D8 Audit log")]
    D9[("D9 Approved guideline chunks")]
    APP --> P1 --> D1
    ADM --> P2 --> D2
    D2 --> P3
    APP -- "form data" --> P3 --> D3
    APP -- "files" --> P4 --> D4
    P4 -- "job" --> P5
    D4 --> P5 --> D5
    D3 --> P6
    D5 -- "human-verified facts" --> P6
    D2 -- "pinned rule set" --> P6 --> D6
    D6 --> P7
    OFF -- "verify / defective / reject" --> P7 --> D7
    P7 -- "deficiency" --> P9
    D7 --> P8
    COM -- "assessment / decision" --> P8 --> D7
    P8 --> P9 -- "status" --> APP
    APP -- "question" --> P10
    D9 --> P10 -- "cited answer" --> APP
    P1 & P2 & P7 & P8 -. "events" .-> D8
```

## Level 2 — P3/P4/P5: submission and document processing
```mermaid
flowchart TB
    APP["Applicant"]
    OFF["Officer"]
    P31(("3.1 Save draft"))
    P32(("3.2 Validate & submit<br/>(idempotency key)"))
    P41(("4.1 Issue upload session"))
    P42(("4.2 Confirm upload<br/>(size, checksum)"))
    P43(("4.3 Quarantine & scan"))
    P51(("5.1 Enqueue job<br/>(outbox)"))
    P52(("5.2 Dispatch to AI service<br/>(retry, backoff)"))
    P53(("5.3 OCR, classify, extract,<br/>compare, flag"))
    P54(("5.4 Ingest result<br/>(idempotent callback)"))
    P55(("5.5 Officer review<br/>confirm / correct"))
    D3[("D3 Applications")]
    D4[("D4 Private storage")]
    DJ[("Jobs outbox")]
    D5[("D5 AI results")]
    DR[("Review values")]
    D8[("D8 Audit")]
    APP --> P31 --> D3
    APP --> P41 --> P42 --> D4
    P42 --> P43 --> P51 --> DJ --> P52 --> P53
    D4 --> P53
    P53 -- "result JSON (R§5.5)" --> P54 --> D5
    D5 --> P55
    OFF --> P55 --> DR
    P54 -.-> D8
    P55 -.-> D8
    D3 --> P32
    DR -- "verified facts" --> P32
```
Implemented today: 5.1, 5.2 and 5.4 (jobs table, dispatcher, callback), plus the 5.3 stub contract. The rest is DESIGN.
