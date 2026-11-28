# 03 — Stakeholders and user requirements

**Capstone activity:** CAP-03 · **Prepared:** 2026-11-28.
**Basis:** the problem statement [R6], official guideline roles (SRC-001 §5, SRC-002 §3), the Implementation-Ready Report (R§1.5) and the master prompt.
**No stakeholder interviews have been conducted.** Requirements are derived from documents; validating them with real users is listed as future work.
**Role model status:** PROPOSED. It depends on approval of Conflicts 1–2 (DECISIONS §C). Official role names are given in brackets.

## 1. Stakeholder catalogue
| # | Stakeholder | Official counterpart | Scope | Primary goals |
|---|---|---|---|---|
| S1 | Student / applicant | applicant / research scholar | own records | find eligible schemes, apply once, know status and next action, fix defects fast |
| S2 | Institute verification officer | Institute Nodal Officer (PMS §5.1); University Nodal Officer (NFST §3.4) | own institution | verify the applicant's institute data and documents; mark verify, defective or reject |
| S3 | District officer | District Nodal Officer (PMS §5.2) | own district | second-level verification; monitor institute pendency |
| S4 | State officer | State Nodal Officer (PMS §5.2) | own State | third-level verification; State sanction (PMS) |
| S5 | Ministry scrutiny officer | MoTA Scholarship Division (NFST §3.4 online verification) | assigned schemes | central verification (NFST); monitoring (PMS §5.3) |
| S6 | Selection committee member | Selection Committee (NFST §3.6) | scheme | review the merit list and record assessments |
| S7 | Approving authority | "Decision of the Ministry … final" (NFST §3.7) | scheme | record official approve, reject or waitlist decisions with reasons |
| S8 | Ministry / scheme administrator | MoTA Scholarship Division | ministry | configure schemes and rules from guidelines; publish versions; monitor dashboards |
| S9 | Fellowship administrator | MoTA + university (NFST §3.8, §4) | fellowship schemes | joining, quarterly continuation, progress reports, completion |
| S10 | Grievance / helpdesk officer | State helpdesk (PMS §6.1); MoTA grievance portal (NFST §7) | scheme/State | resolve queries and grievances |
| S11 | Auditor | — (report R§1.5) | read-only | inspect audit trails and decisions |
| S12 | System administrator | — | platform | users, roles, system health; **no policy or decision authority** |

## 2. Requirements per stakeholder
IDs map to the SRS (04-SRS.md). Priority: P0 MVP, P1 pilot, P2 later.

### S1 Student / applicant
| ID | Requirement | Pri |
|---|---|---|
| UR-S1-01 | Register with email and password; verify email with an OTP; reset password | P0 |
| UR-S1-02 | Maintain a profile once and reuse it across schemes; see profile completeness | P0 |
| UR-S1-03 | Browse published schemes with year, dates, eligibility summary, documents and official source link | P0 |
| UR-S1-04 | Run a preliminary eligibility check that explains each rule and what information is missing; clearly not an official decision | P1 |
| UR-S1-05 | Fill a scheme-specific form, save a draft, and resume later | P0 |
| UR-S1-06 | Upload required documents; see accepted formats; see processing status and machine-extracted values (labelled as such) | P0 |
| UR-S1-07 | Submit once (retries safe) and receive a reference number and receipt | P0 |
| UR-S1-08 | Track status in plain language with one clear next action; see a timeline without internal notes | P0 |
| UR-S1-09 | Receive deficiency notices with reason and due date; respond with corrected documents; history kept | P0 |
| UR-S1-10 | Raise and track grievances | P1 |
| UR-S1-11 | (Fellowship) submit joining, progress reports and the thesis upload confirmation; see continuation status | P1 |
| UR-S1-12 | Ask the assistant questions and get answers with citations, or a clear "cannot verify" | P1 |
| UR-S1-13 | Use the application in English or Hindi, on mobile, with a keyboard or screen reader | P0 |

**Journey (Post-Matric, M2):** register → verify email → profile → find "Post-Matric (DEMO)" → preliminary check → draft → upload ST, income and marks documents →
submit → receipt → institute marks it defective → student uploads a corrected certificate → district verifies → state verifies → approving authority approves →
student sees "Approved" with next steps.

### S2–S5 Verification officers (institute / district / state / ministry)
| ID | Requirement | Pri |
|---|---|---|
| UR-OF-01 | See only applications in their jurisdiction and stage (institution, district, State, scheme) | P0 |
| UR-OF-02 | Work queue with filters, ageing and SLA due dates | P0 |
| UR-OF-03 | Document review: original preview beside the extracted fields, confidence, mismatch flags and applicant-declared values, with machine and human values visually distinct | P0 |
| UR-OF-04 | Confirm or correct extracted fields, with a reason; corrections audited | P0 |
| UR-OF-05 | See the eligibility result per rule with sources and the pinned rule version | P0 |
| UR-OF-06 | Actions per official guideline: **verify (forward to next stage) / mark defective (with reason and due date) / reject (with reason)**. Whether level officers may reject depends on Conflict 6. | P0 |
| UR-OF-07 | See duplicate and anomaly flags with explanations and record a disposition; flags never auto-reject | P1 |
| UR-OF-08 | Monitor pendency of lower levels (district/state) | P1 |

### S6–S7 Selection committee and approving authority
| ID | Requirement | Pri |
|---|---|---|
| UR-SC-01 | View eligible applications with the computed merit score, its formula, inputs and version (e.g. NFST 50% NET + 50% PG) | P0 |
| UR-SC-02 | See category-slot allocation (Divyangjan, PVTG, Female, ST Others) as decision support | P1 |
| UR-SC-03 | Record committee assessment and recommendation | P0 |
| UR-AA-01 | Record official approve / reject / waitlist with a reason code, explanation and confirmation step; only this role can | P0 |

### S8 Scheme administrator
| ID | Requirement | Pri |
|---|---|---|
| UR-AD-01 | Create scheme versions per academic year from an official source (URL, checksum, page references) | P0 |
| UR-AD-02 | Define form fields, required documents, scrutiny stages and rules; mark rules NEEDS_VERIFICATION | P0 |
| UR-AD-03 | Validate, submit for review, get a second person's approval, publish; published versions are immutable | P0 |
| UR-AD-04 | Upload and approve knowledge documents for the assistant | P1 |
| UR-AD-05 | Dashboards: applications by status, scheme, State/district; pendency; processing times; document and grievance statistics; downloadable reports | P1 |

### S9 Fellowship administrator · S10 Grievance officer · S11 Auditor · S12 System admin
| ID | Requirement | Pri |
|---|---|---|
| UR-FA-01 | Award records; joining; quarterly continuation approval; annual progress; completion; status-only payment ledger | P1 |
| UR-GO-01 | Grievance queue; assign, respond, escalate, resolve; applicant sees updates | P1 |
| UR-AU-01 | Read audit trail and decision history; verify audit chain integrity; no write access | P1 |
| UR-SA-01 | Manage users and scoped role grants; cannot publish policy or decide applications | P0 |

## 3. Permission matrix (PROPOSED, pending Conflicts 1–2 and 6)
Legend: ✔ allowed · S = only in own scope · — not allowed.
| Action | Applicant | Institute | District | State | Ministry scrutiny | Committee | Approving auth. | Scheme admin | Fellowship admin | Grievance | Auditor | Sys admin |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Own profile / application | ✔ | — | — | — | — | — | — | — | — | — | — | — |
| View application | own | S | S | S | S | S | S | aggregate | S | S (linked) | read | — |
| Verify / forward | — | S | S | S | S | — | — | — | — | — | — | — |
| Mark defective | — | S | S | S | S | — | — | — | — | — | — | — |
| Reject | — | (C6) | (C6) | (C6) | (C6) | — | S | — | — | — | — | — |
| Committee assessment | — | — | — | — | — | S | — | — | — | — | — | — |
| Approve / waitlist | — | — | — | — | — | — | S | — | — | — | — | — |
| Publish scheme version | — | — | — | — | — | — | — | ✔ (2nd approver) | — | — | — | — |
| Fellowship continuation | — | (university) | — | — | — | — | — | — | S | — | — | — |
| Manage users | — | — | — | — | — | — | — | — | — | — | — | ✔ |
| Read audit log | — | — | — | — | — | — | — | — | — | — | ✔ | — |

## 4. Non-functional expectations by stakeholder
| Stakeholder | Expectation | NFR |
|---|---|---|
| Applicants (often mobile, low bandwidth, varied literacy) | fast first load, Hindi, plain language, accessible | NFR-PERF-01, NFR-ACC-01, NFR-I18N-01 |
| Officers | correct scoping; never see other jurisdictions' data | NFR-SEC-01/02 |
| Ministry | reproducible decisions; audit trail | FR-AUD-01, eligibility replay |
| Everyone | personal data protected; no real data in demo | NFR-SEC-02 |
