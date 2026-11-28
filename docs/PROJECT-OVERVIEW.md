# 01 — Project overview
Source: Implementation-Ready Report (R) §1. Status legend: ✅ implemented · 🟡 partial · ⏳ planned.

## Summary
TribalEduAI is a configurable, secure and auditable platform for administering Scheduled Tribe (ST) scholarships and fellowships.
It covers discovery, profile, application, documents, AI-assisted document processing, deterministic eligibility, officer
scrutiny, selection, decision communication, grievances and post-award fellowship tracking.
**AI is assistive only.** It must not approve, reject, rank or award (R§1.1).

## Objectives (R§1.3)
One configurable applicant experience · versioned scheme configuration · mechanical document processing with uncertainty surfaced ·
deterministic, explainable, reproducible eligibility · clear status and next actions · committee/approval/award/continuation records ·
auditable dashboards · accessible, multilingual, low-bandwidth use.

## Scope (R§1.4)
| In MVP | Not in MVP unless approved |
|---|---|
| Accounts, profiles, catalogue, dynamic forms | Replacing NSP or Ministry portals |
| Upload, OCR, classification, extraction, review | Treating OCR output as proof of authenticity |
| Configurable, versioned eligibility rules | AI-based rejection or merit selection |
| Scrutiny, deficiency, selection, approval workflow | Real fund transfers or disbursement |
| Notifications, grievances, audit, dashboards | Unapproved Aadhaar, DigiLocker, DBT or bank integrations |
| Award and fellowship status tracking | Opaque predictive scoring |

## Roles
The report's 9 roles are combined with the master prompt's personas (12 roles). See PROJECT-CONTEXT §4, which is pending approval of Conflicts 1–2 in DECISIONS §C.

## Pilot schemes (accepted, OD-P03)
Post-Matric Scholarship for ST students, and the National Fellowship for ST Students (NFST). Both are configured from official MoTA
guidelines through the policy-source process ([policy-sources](policy-sources/README.md)). Historical values are never copied without verification (R§1.7).

## Success indicators (R§1.8)
| Metric | Pilot target | How we measure | Status |
|---|---|---|---|
| Audit coverage | 100% of critical actions | critical-action catalogue vs emitted events | 🟡 audit chain in place |
| Eligibility reproducibility | 100% | replay snapshot against the same rule version | ⏳ Phase 6 |
| OCR field accuracy | ≥ 90% on the curated set | field-level match vs labels | ⏳ Phase 5 |
| RAG grounded answers | ≥ 95% | human-reviewed citation evaluation | ⏳ Phase 9 |
| Cross-user access violations | 0 | automated IDOR tests | ⏳ Phase 2 |
| Status visibility | ≤ 60 s | event timestamp vs portal | ⏳ Phase 7 |
