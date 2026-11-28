# 06 — Eligibility engine
Source: R§6. Implementation: Phase 6. Rule-source handling: D-028.

## Outcomes (R§6.2)
**PASS**: all mandatory rules satisfied; may proceed; not an award. **FAIL**: a mandatory rule conclusively fails on trusted input; goes to
authorised review, and only an authority may reject. **NEEDS_REVIEW**: data is missing, ambiguous, low-trust or unverified.

## Rule model (R§6.3)
A constrained JSON DSL. There is no eval, script or SQL. Operators: EQ/NEQ, LT/LTE/GT/GTE, IN/NOT_IN, AND/OR/NOT, EXISTS, DATE_DIFF, RANGE,
and MATCHES (allow-listed and safe from catastrophic backtracking). Values are typed with no implicit coercion. Example values in the report are illustrative only.

### Source traceability (D-028, added)
Every rule and parameter carries `source {url, document, pageOrSection, retrievedOn}` and
`verification: VERIFIED_FROM_SOURCE | NEEDS_VERIFICATION`. A NEEDS_VERIFICATION rule is evaluated but **can never produce FAIL**:
a false result becomes NEEDS_REVIEW with the reason "rule not verified against official source". Missing thresholds stay `null`.

## Fact provenance (R§6.4)
applicant-entered (unverified) · OCR-extracted (provisional) · human-reviewed · authorised external issuer · derived (formula recorded).
Rules can require a minimum trust level, and lower-trust facts evaluate to UNKNOWN.

## Algorithm (R§6.5) and three-valued logic (R§6.7)
Rules are evaluated in rule-ID order. UNKNOWN maps to `onUnknown` (default NEEDS_REVIEW); FALSE on a mandatory rule gives FAIL.
Overall: any FAIL → FAIL, else any NEEDS_REVIEW → NEEDS_REVIEW, else PASS.
AND: any FALSE → FALSE, else any UNKNOWN → UNKNOWN. OR: any TRUE → TRUE, else any UNKNOWN → UNKNOWN. NOT UNKNOWN = UNKNOWN.

## Reproducibility (R§6.8)
Persist rule_set_id, compiled SHA-256, the normalised input snapshot, evaluator semantic version and per-rule results. Evaluations are never overwritten.
Auditors get a replay endpoint. Fixed timezone (Asia/Kolkata for cutoff dates, stored in UTC) and explicit cutoff dates.

## Kinds (D-019)
`PRELIMINARY`: applicant self-check on declared data; informational only; labelled "not an official decision".
`OFFICIAL`: at submission or re-evaluation, on the pinned rule set.

## Publishing (R§6.9)
DRAFT → VALIDATION → POLICY REVIEW → APPROVAL (a second person) → PUBLISHED (immutable) → RETIRED.

## Acceptance (R§6.10)
Byte-identical replay · NEEDS_REVIEW for missing or low-trust facts · rule ID, explanation and evidence on every result · DSL rejects unsafe input ·
published rules immutable · FAIL never sends a rejection notification by itself · boundary tests for age, income, marks and dates per scheme.
