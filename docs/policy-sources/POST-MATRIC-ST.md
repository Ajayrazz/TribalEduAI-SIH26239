# Post-Matric Scholarship for ST students: extracted rules

**Status: TRANSCRIBED, awaiting second-person review (D-028).** Not yet configured in the application. Every value quotes [SRC-001](SOURCE-REGISTER.md)
with its section and page. `VERIFIED_FROM_SOURCE` means the value appears verbatim in SRC-001. It does **not** mean the policy owner has confirmed it is current.
`NEEDS_VERIFICATION` means the value is missing, State-specific, or ambiguous. The demo configuration will be labelled **DEMO**.

## 1. Scheme facts
| Item | Value | Source | Status |
|---|---|---|---|
| Scheme type | Centrally Sponsored Scheme, **implemented by States/UTs**. MoTA monitors (§5.3). | §1, §10, p.3, 16 | VERIFIED_FROM_SOURCE |
| Coverage | Class XI to Post-Graduation, studies in India | §1, p.3 | VERIFIED_FROM_SOURCE |
| Awarding authority | Government of the applicant's domicile State/UT | §3.1, p.3; §5(iii)(a), p.10 | VERIFIED_FROM_SOURCE |
| Application portal | State's own portal, or NSP if the State has none | §5(i), p.9 | VERIFIED_FROM_SOURCE |
| Payment | DBT into the student's Aadhaar- and mobile-linked bank account | §3.2(d), §5(iii)(b), §10.1 | VERIFIED_FROM_SOURCE (out of scope for the prototype: status only, D-009) |
| Funding share | GoI 75% / State 25%; NE and hilly States 90/10; UTs without legislature 100% | §10, p.16 | VERIFIED_FROM_SOURCE |
| Effective from | Fresh applicants on/after 1.4.2022 | cover; §3.4.1 Note 2, p.6 | VERIFIED_FROM_SOURCE |

## 2. Eligibility rules (candidates for the rule DSL)
| Rule ID | Condition | Source | Status | Engine notes |
|---|---|---|---|---|
| PMS-R01 | Applicant belongs to a Scheduled Tribe notified for their **domicile** State/UT | §3.2(a), p.3 | VERIFIED_FROM_SOURCE | Fact: ST certificate (human-verified). Unknown → NEEDS_REVIEW |
| PMS-R02 | Passed Matriculation / Higher Secondary or higher, from a recognised board or university | §3.2(b), p.3 | VERIFIED_FROM_SOURCE | |
| PMS-R03 | Family income from all sources ≤ **₹2,50,000 per annum** | §3.2(c), p.3; §3.3, p.5 | VERIFIED_FROM_SOURCE | Store in minor units; `LTE` |
| PMS-R03a | Income = combined income of both parents if both work; other earning family members excluded; if one parent is alive, that parent's income only | §3.3 I–III, p.5 | VERIFIED_FROM_SOURCE | Derived fact with recorded formula |
| PMS-R03b | **Orphan supported by a guardian: income criterion does not apply** | §3.3 IV, p.5 | VERIFIED_FROM_SOURCE | `OR(is_orphan, income ≤ limit)` |
| PMS-R03c | Income = gross, without Income-Tax Act exemptions or deductions | §3.3 Note 1 | VERIFIED_FROM_SOURCE | Officer guidance |
| PMS-R03d | Income certificate taken once at admission and valid for the whole course. Salaried employees: previous financial year's income | §3.3 Notes 2–3 | VERIFIED_FROM_SOURCE | Renewal does not re-check income |
| PMS-R03e | Self-declarations or affidavits of income **not acceptable**; certificate from a notified competent authority | §6 Note 1, p.12 | VERIFIED_FROM_SOURCE | Document rule |
| PMS-R04 | Valid account in a Scheduled Bank linked with Aadhaar and mobile | §3.2(d), p.3 | VERIFIED_FROM_SOURCE | **Not verifiable in the prototype** (no Aadhaar/bank integration). Declared only → NEEDS_REVIEW. See Conflict C-10 |
| PMS-R05 | Not receiving any other scholarship (one scholarship/stipend at a time; may opt for the more beneficial one) | §3.2(e), p.3; §3.2.2, p.4–5 | VERIFIED_FROM_SOURCE | Declaration plus de-duplication (§6.2) |
| PMS-R06 | Course recognised and pursued in an eligible institution category (10 categories, i–x) | §3.2(f), p.3–4 | VERIFIED_FROM_SOURCE | Needs an institution registry (`institution.category`) |
| PMS-R07 | **Not** studying at a Top Class Institute covered by the National Scholarship (Top Class) scheme | §3.2 Note 1, p.4 | VERIFIED_FROM_SOURCE (rule); list NEEDS_VERIFICATION | List of 252/265 institutes not yet collected |
| PMS-R08 | No scholarship for a course in a different stream after completing a course (e.g. B.Com after B.A.) | §3.2.1, p.4 | VERIFIED_FROM_SOURCE | Hard to formalise → always NEEDS_REVIEW (officer) |
| PMS-R09 | Non-government institutions must be **empanelled** by the domicile State | §4(a), p.8; §5(iii)(a), p.10 | VERIFIED_FROM_SOURCE | `institution.empanelled_by_state` (State data, NEEDS_VERIFICATION) |
| — | Age limit | not in SRC-001 | **No such rule in the guideline**: do not configure | |
| — | Minimum marks | not in SRC-001 | **No such rule in the guideline**: do not configure | |

## 3. Value of scholarship
### 3.1 Course groups (§3.4.1 Table 1, p.6)
Group I: professional degree/PG/PG Diploma/MPhil/PhD · Group II: non-professional degree/PG (BA/BSc/BCom, MA/MSc/MCom) ·
Group III: vocational, ITI, 3-year polytechnic diplomas · Group IV: post-matric non-degree (Class XI–XII). **VERIFIED_FROM_SOURCE.**

### 3.2 Fee component
| Item | Value | Source | Status |
|---|---|---|---|
| Fee amount | Fixed by the **State Level Fee Fixation Committee** | §3.4.1 Note 1, p.6 | Values NEEDS_VERIFICATION (State-specific; not in SRC-001) |
| GoI ceiling, private institutes | Engineering ₹2,50,000/yr · MBBS/MS/MD ₹6,00,000/yr · other courses ₹1,00,000/yr | §3.4.1 Note 1, p.6 | VERIFIED_FROM_SOURCE |

### 3.3 Stipend (§3.4.2 Table 2, p.7): VERIFIED_FROM_SOURCE
| Group | Hosteller monthly / annual | Day scholar monthly / annual |
|---|---|---|
| I | ₹1,200 / ₹12,000 | ₹550 / ₹5,500 |
| II | ₹820 / ₹8,200 | ₹530 / ₹5,300 |
| III | ₹570 / ₹5,700 | ₹300 / ₹3,000 |
| IV | ₹380 / ₹3,800 | ₹230 / ₹2,300 |

Paid from 1 April or the month of admission, whichever is later, for **at most 10 months** a year (§7, p.13).
**Additional disability allowance:** ₹800/month (₹9,600/yr) for hostellers, ₹600/month (₹7,200/yr) for day scholars. It also applies to leprosy-cured students and students with sickle-cell anaemia or thalassaemia (§3.4.2 Note 4, p.8).
Deemed hostel: approved by the Head of Institution, with at least 5 students and a common mess (Note 3).

## 4. Required documents (§6, p.12): VERIFIED_FROM_SOURCE
a. Aadhaar number (**not collected by the prototype**: C-10) · b. Domicile certificate · c. Certificates/diplomas/degrees of all examinations passed ·
d. Last qualifying marks (percentage, or equivalent for CGPA/OGPA) · e. ST certificate from the State/UT competent authority · f. Family income certificate ·
g. Disability certificate (if applicable) · h. Passport-size photograph.
The State may fetch certificates through DigiLocker (§6). **Not integrated (D-008).**

## 5. Workflow (maps to TribalEduAI scrutiny stages)
| Step | Actor | Allowed actions | Source |
|---|---|---|---|
| Registration and application | Student, on the State/NSP portal | submit; rectify when marked defective | §5(iii), p.10 |
| **Level 1** verification | **Institute Nodal Officer (INO)** | **verify / reject / mark defective, with reasons shown to the student**; keeps physical copies | §5.1, p.10–11 |
| **Level 2/3** verification | **District / State Nodal Officer** | **verify / mark defective / reject, with reasons**; monitor pendency | §5.2, p.11 |
| Ministry | MoTA | monitors; sets guidelines and portal requirements; checks scheme configuration | §5.3, p.11–12 |
| Helpdesk / grievance | State helpdesk | first-level assistance; escalation | §6.1, p.12–13 |
| De-duplication | State | maintain a beneficiary database across schemes | §6.2, p.13 |

**Suggested timeline** (§8, p.15; "only suggestive"): registration 1 Apr–30 Sep · institute verification by 30 Oct · Institute/State verification by 15 Nov ·
disbursement by 31 Dec (fresh) / 15 Nov (renewal). Configure as DEMO dates per academic year.

## 6. Renewal and continuation (§7, p.13–14)
Valid for the whole course, subject to good conduct and attendance · renewed yearly if the previous class was passed · a failed year gets no scholarship until the class is cleared (illness exception with medical certificate) ·
late first-year applicants are covered for the remaining duration · no stipend during paid internships · cancellation and recovery for false statements (blacklisting) · cancellation for changing course or institution without approval.

## 7. Open points for review
1. Is SRC-001 still the latest version? No later amendment was found on 2026-11-28 (see "Not yet collected").
2. Fee amounts are State-specific. The demo uses one synthetic State with fee values marked **DEMO / NEEDS_VERIFICATION**.
3. The Top Class Institute list is needed for PMS-R07.
4. Aadhaar-linked bank account (PMS-R04) and Aadhaar number (§6a) cannot be verified in the prototype (C-10).
