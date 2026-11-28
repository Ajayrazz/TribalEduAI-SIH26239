# National Fellowship for Higher Education of ST Students (NFST): extracted rules

**Status: TRANSCRIBED, awaiting second-person review (D-028).** Base guideline [SRC-002](SOURCE-REGISTER.md) (2021-22 to 2025-26, Part A), as amended by
SRC-003 (rates), SRC-004 (selection from 2025-26) and SRC-005/006 (2025-26 notices). Where a later notice changes a value, the later one applies and the change is noted.

## 1. Scheme facts
| Item | Value | Source | Status |
|---|---|---|---|
| Type | Central Sector Scheme, 100% MoTA-funded, **implemented by MoTA directly** | SRC-002 Intro (i) | VERIFIED_FROM_SOURCE |
| Courses | M.Phil, Ph.D (SRC-002). **The 2025-26 notice invites applications for Ph.D programmes only.** | SRC-002 §2; SRC-005 | VERIFIED; M.Phil status for new awards NEEDS_VERIFICATION |
| Portal | https://fellowship.tribal.gov.in (applications once a year; usually 1 Jul–30 Sep) | SRC-002 §3.1 | VERIFIED_FROM_SOURCE |
| 2025-26 window | Open 1 Aug 2025 to 30 Sep 2025 (5:30 PM). An extension notice to 15.10.2025 is linked but **not yet read**. | SRC-005 | VERIFIED (dates); extension NEEDS_VERIFICATION |
| Fresh awards per year | **750**; unused slots carried forward; no State/University ceiling | SRC-002 §2.5; SRC-005 | VERIFIED_FROM_SOURCE |
| Payment | Quarterly, DBT via PFMS through a designated bank, to an Aadhaar- and mobile-linked account | SRC-002 §4.1 | VERIFIED (status-only in prototype) |

## 2. Eligibility rules
| Rule ID | Condition | Source | Status | Engine notes |
|---|---|---|---|---|
| NFST-R01 | Scheduled Tribe candidate (ST/PVTG certificate from a competent authority) | SRC-002 §3.3 | VERIFIED_FROM_SOURCE | |
| NFST-R02 | Passed Post-Graduation / Master's degree | SRC-002 §2, §2.1 | VERIFIED_FROM_SOURCE | SRC-004 also accepts a 4-year Bachelor's with Research (NEP 2020) for merit scoring |
| NFST-R03 | **Minimum 55% marks** at the final PG examination/grading | SRC-002 §2.1(ii) | VERIFIED_FROM_SOURCE | CGPA conversion must use the University's formula (document required) |
| NFST-R04 | **Maximum age 36 years as on 1 July** of the award year | SRC-002 §2.3 | VERIFIED_FROM_SOURCE | `DATE_DIFF(dob, {year}-07-01) ≤ 36y`; fixed timezone |
| NFST-R05 | **No income criterion** | SRC-002 §2.2 | VERIFIED_FROM_SOURCE | Do **not** configure an income rule |
| NFST-R06 | Admitted to regular, full-time M.Phil/Ph.D in an institution under §2.4 (UGC 2(f)/12(B), deemed universities, Govt-funded institutions, Institutes of National Importance) | SRC-002 §2.4 | VERIFIED_FROM_SOURCE | Institution registry with category |
| NFST-R07 | **From 2025-26: must appear in and qualify UGC-NET / CSIR-NET** | SRC-004 ¶2–3 | VERIFIED_FROM_SOURCE | Whether NET-JRF specifically or NET (any qualification) is required is ambiguous → **NEEDS_VERIFICATION** |
| NFST-R08 | Not availing any other Union/State fellowship or scholarship for the same study (refund required if already received) | SRC-002 §2.6.1 Note 1; §3.8(I) | VERIFIED_FROM_SOURCE | Declaration + NOC document |
| NFST-R09 | Aadhaar mandatory (Section 7 notification); documents through DigiLocker | SRC-002 §3.2 | VERIFIED_FROM_SOURCE | **Not implementable in the prototype** → C-10 |

## 3. Selection (merit-based, by a committee): not an eligibility rule
| Item | Value | Source | Status |
|---|---|---|---|
| Merit score (from 2025-26) | **50% × NET (UGC/CSIR) marks + 50% × Master's (or 4-year Bachelor's with Research) marks**, on a scale of 100 | SRC-004 ¶3; reaffirmed in SRC-006 ¶3 | VERIFIED_FROM_SOURCE |
| Merit score (2021-22 to 2024-25) | Marks in the post-graduation examination | SRC-002 §2.5(i), §3.5 | Superseded for 2025-26 |
| Normalisation of NET scores | **Not done**; under representation, "may be considered while revising … in the future" | SRC-006 ¶2–4 | VERIFIED_FROM_SOURCE |
| Category slots, in priority order | Divyangjan 38 (5%, ≥40% disability) → PVTG 25 → Female 225 (30%, includes Divyangjan and PVTG women) → ST Others 462. Unfilled slots cascade to the next category. | SRC-002 §2.5(ii)–(iv) | VERIFIED_FROM_SOURCE |
| Admission offers at IITs/AIIMS/IIMs/IISERs | Given priority; ST-Others slots reduced proportionately | SRC-002 §2.5 Note-1 | VERIFIED_FROM_SOURCE |
| Selection committee | Secretary (MoTA) chair; JS & FA; JS Scholarship; Director/DS Scholarship; MoSJE representative; UGC representative | SRC-002 §3.6 | VERIFIED_FROM_SOURCE |
| Outcome | Provisional merit list published on the Ministry website; **"Decision of the Ministry … shall be final"** | SRC-002 §3.7 | VERIFIED_FROM_SOURCE |

The engine computes the merit score deterministically **as decision support** and shows it to the committee. The committee and the approving authority decide (R§1.1).

## 4. Value of fellowship
| Component | Value | Source | Status |
|---|---|---|---|
| M.Phil | **₹37,000 per month** | SRC-003 (w.e.f. 01.01.2023; was ₹31,000) | VERIFIED_FROM_SOURCE |
| Integrated M.Phil + Ph.D / Ph.D | **₹37,000 p.m. for the first two years; ₹42,000 p.m. for the balance three years** | SRC-003 (was ₹31,000 / ₹35,000) | VERIFIED_FROM_SOURCE |
| Contingency per year | M.Phil: ₹10,000 (Humanities/Social Sciences), ₹12,000 (Science/Engineering/Technology) · Ph.D: ₹20,500 (H&SS), ₹25,000 (S/E/T) | SRC-002 §2.6; SRC-003 says "other terms … remain same" | VERIFIED_FROM_SOURCE |
| HRA | "Equal to UGC rates [8% or 16% or 24% based on city]"; not admissible if hostel provided | SRC-002 §2.6, §2.6.1 | Percentages NEEDS_VERIFICATION (a "Revised HRA" circular exists; not collected) |
| Escort allowance (Divyangjan) | ₹2,000 per month | SRC-002 §2.6 | VERIFIED_FROM_SOURCE |

## 5. Tenure, continuation, completion
| Item | Value | Source |
|---|---|---|
| Tenure | M.Phil 2 years; M.Phil+Ph.D or Ph.D 5 years (or until dissertation submission, whichever is earlier); maximum 5 years in total | SRC-002 §2.1, §5.4 |
| Effective date | From the selection year; duration counted from admission/registration, whichever is earlier; no payment for years before selection | SRC-002 §4.2 |
| Joining | Join and submit the joining report within **1 month** of the provisional award letter, or the award may be cancelled (wait-list used) | SRC-002 §3.8 |
| Quarterly continuation | University uploads a continuation certificate each quarter (deadlines 10 Jul / 10 Oct / 10 Jan / 10 Apr); the Ministry approves; the university marks HRA | SRC-002 §3.8 checklist II–III |
| Annual progress report | After each year, the fellow submits a progress report (university / tribal repository portal) | SRC-002 §3.8 checklist IV |
| Completion | Submit degree and completion certificate; **upload the thesis to repository.tribal.gov.in before the last quarter's payment is released** | SRC-002 §4.3 |
| Transfer / subject change | Prior approval of both universities with NOCs; Ministry approves transfer | SRC-002 §5.1–5.2 |
| Discontinuation | Undertaking with reasons; university marks it discontinued | SRC-002 §5.3 |
| Leave | 30 days/yr; maternity/paternity (fellowship paused and tenure extended); intermittent break up to 1 yr for women (3 times); academic leave 1 yr without fellowship | SRC-002 §5.5 |
| Cancellation | Proven misconduct certified by the university, or found ineligible later | SRC-002 §6 |
| Refund rule | SRC-007 (2017) required a 50% refund on discontinuation; **SRC-002 does not restate it** → NEEDS_VERIFICATION | SRC-007 §16.1 |

## 6. Documents
**Application** (SRC-002 §3.3): photograph · ST/PVTG certificate · Class 10 certificate (date of birth) · Divyangjan certificate (if applicable) · PG mark sheet
(aggregate %, or CGPA with the University's conversion formula) · admission/joining certificate · IIT/AIIMS/IIM/IISER offer letter (if applicable). From 2025-26, also the NET/CSIR score card (implied by SRC-004; exact document NEEDS_VERIFICATION).
**After selection** (SRC-002 §3.8): joining report · refund receipt (if another fellowship was received) · signed checklist · NOC on non-availing of other fellowships.
**Continuation:** quarterly continuation certificate · HRA certificate · annual progress report · thesis at completion.

## 7. Workflow (maps to TribalEduAI)
Student applies on the portal → **University/Institute Nodal Officer verifies** against physical documents → **Ministry verifies online**. A discrepancy marks the application
**defective**; the student corrects and resubmits through the institute → merit list → **Selection Committee** → provisional award published →
joining → quarterly continuation → annual progress → completion (SRC-002 §3.4–§4.3). Grievances go to MoTA's grievance portal (SRC-002 §7).
NFST has **no district or state level**. It shows why scrutiny stages must be configurable per scheme (Conflict 5).
