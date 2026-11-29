# 01 — Problem statement and existing portal study

**Capstone activity:** CAP-01 · **Prepared:** 2026-11-28 · **Method:** read the official problem statement, the public pages of each portal, and the official scheme
guidelines (docs/policy-sources). Only publicly accessible pages were studied; **no portal was logged into**, so the internal screens of each portal are not described.
Each statement is tagged **[V]** (verified from the cited official source) or **[A]** (assumption or inference, to be validated).

## 1. Problem statement SIH26239 (verified from https://sih.gov.in/sih2026PS, retrieved 2026-11-28)
- **Title:** AI-Enabled Scholarship and Fellowship Management System for Scheduled Tribes · **Ministry:** Ministry of Tribal Affairs ·
  **Category:** Software · **Theme:** Smart Education. **[V]**
- **Background:** MoTA schemes "such as the National Fellowship for Scheduled Tribe (NFST) … and the National Overseas Scholarship (NOS)". The process
  spans registration, application, documents, eligibility verification, scrutiny, screening, selection, communication and post-selection/fellowship management.
  Several stages are manual, which causes "processing delays, repetitive administrative effort, limited real-time visibility and scope for errors". **[V]**
- **Expected solution, five capabilities:**
  1. end-to-end digital application management
  2. eligibility and document verification using **configurable scheme-specific rules** and AI tools such as OCR/document intelligence
  3. transparent screening and **merit-based selection with human oversight**
  4. tracking and workflow, including deficiency identification, communication and resubmission
  5. dashboards and analytics for MoTA **[V]**
- **Data links given:** tribal.nic.in/ScholarshiP.aspx, dbttribal.gov.in/AllScheme.aspx. **[V]**
- **Related but separate:** SIH26238 "Unified Scholarship Mobile Application for Tribal Students", which covers all five schemes. It is not our scope. **[V]**

> **Scope observation.** The statement's examples are NFST and NOS, both **Central Sector Schemes administered directly by MoTA** [V: dbttribal scheme list;
> SRC-002]. Post-Matric is a **Centrally Sponsored Scheme implemented by States**, with MoTA monitoring (SRC-001 §5.3) [V]. Our first milestone uses Post-Matric
> (team decision). Covering NFST next keeps the solution aligned with the statement's emphasis. Raised with the team.

## 2. MoTA's scholarship schemes (dbttribal.gov.in/AllScheme.aspx, retrieved 2026-11-28) [V]
| Scheme | DBT scheme code | Type | Benefit | Status |
|---|---|---|---|---|
| Post-Matric Scholarship for ST Students | BVOBC | Centrally Sponsored | In cash | Active |
| Pre-Matric Scholarship for ST Students | BPVGK | Centrally Sponsored | In cash | Active |
| Top Class Education for ST Students | A023B | Central Sector | In cash | Active |
| National Fellowship for ST Students | ARG45 | Central Sector | In cash | Active |
| National Overseas Scholarship | AZKMI | Central Sector | In others | Active |

## 3. Portals studied
### 3.1 National Scholarship Portal: https://scholarships.gov.in
- **Features visible publicly [V]:** run under MeitY; Academic Year 2026-27; logins for Student, Institute and Officer; **One Time Registration (OTR)** and an OTR mobile app;
  scheme list and eligibility; "Track Your Payment"; Aadhaar seeding status and guidance; AISHE/UDISE+ code lookup for institutes; scheme-wise and district-wise nodal officer lists;
  Grievance Redressal Officers and grievance registration; public dashboard and lists of processed applications; NSP and PFMS helpdesks; CSC login; a virtual assistant ("VANI");
  an accessibility toolbar (text size, contrast); a language selector (English, Hindi and several Indian languages).
- **Role in our schemes [V]:** States without their own portal may use NSP for Post-Matric (SRC-001 §5(i)).
- **Limitations [A]:**
  - The application data model is generic, with no scheme-specific explainable eligibility.
  - Verification depends on manual institute checks.
  - Delays are widely reported in the press, but no peer-reviewed delay measurement was found (see the literature review).

### 3.2 DBT Tribal: https://dbttribal.gov.in
- **Purpose [V]:** MoTA's DBT/MIS portal for the Pre- and Post-Matric data States share. Uploads by web service, Excel/CSV or manual entry; a communication module (UC/SOE uploads,
  bulk SMS and email to States); a grievance module **for States** (technical issues, fund mismatches); a dynamic dashboard (SRC-001 §12.1).
- **Limitation [V/A]:** it aggregates beneficiary and fund data from States. It is **not** an applicant-facing application and verification system [V], so applicant-level scrutiny happens
  on 30+ different State portals or NSP [A].

### 3.3 National Tribal Fellowship Portal (NFST): https://fellowship.tribal.gov.in
- **Features [V]:**
  - guidelines and amendments; circulars (fellowship revision, revised HRA, extensions, SOP)
  - instruction manuals (application, UMANG app, DigiLocker, verification module); FAQ; institution lists by UGC category
  - provisionally selected candidate lists 2017-18 to 2025-26; state-wise ST list and PVTG list; dashboard; grievances
  - **DigiLocker registration**; logins for fresh students, earlier-selected students, renewal (M.Phil→Ph.D), University/Institute and the MoTA Scholarship Division
- **Workflow [V, SRC-002]:** student applies → university nodal officer verifies against physical documents → Ministry verifies online (defective → student corrects → institute re-verifies) →
  merit list → selection committee → provisional award → joining within 1 month → bank-portal linking → quarterly continuation certificates → annual progress → thesis upload.
- **Observed issue [V]:** the portal shows that university-level verification for 2025-26 was **extended to 31/12/2025**. The 2025-26 provisional merit list was published on
  **21.07.2026** (SRC-006). That is about 12 months after applications opened on 1 Aug 2025 (SRC-005).
- **Observed issue [V]:** SRC-006 records representations from science-stream candidates about un-normalised UGC-NET vs CSIR-NET scores. The Ministry kept the list
  and noted the concern for future revision. This is a transparency and explainability gap in merit computation.

### 3.4 National Overseas Scholarship Portal: https://overseas.tribal.gov.in
- **Features [V, portal "About" text]:** Central Sector Scheme; **20 fresh awards per year** for Master's, Ph.D and Post-Doctoral study abroad; DigiLocker integration (fetch plus upload);
  queries and grievances; individual and bulk SMS and email alerts; dashboard. The 2026-27 application deadline was extended to 31 July 2026.
- NOS guidelines **not yet collected**. NOS is out of the first milestone.

### 3.5 Ministry scholarship page: https://tribal.nic.in/ScholarshiP.aspx
A document hub: guidelines, amendments, circulars, FAQs, instruction manuals and result lists for all five schemes. It is the authoritative source for our policy register. **[V]**

## 4. Cross-portal workflow (synthesised from SRC-001 and SRC-002) [V]
```
Applicant ──apply──▶ Portal (State/NSP or MoTA scheme portal) ──▶ Institute/University nodal officer (verify | defective | reject)
   ▲                                                                   │
   └──── rectify defect ◀──────────── defective ◀──────────────────────┤
                                                                       ▼
            [PMS] District/State nodal officer (verify | defective | reject)        [NFST] Ministry online verification (defective loop)
                                                                       ▼
            [PMS] State sanction → DBT (PFMS)                         [NFST] Merit list → Selection Committee → provisional award → quarterly DBT
```

## 5. Limitations of the current landscape and the opportunity for TribalEduAI
| # | Limitation | Evidence | TribalEduAI response |
|---|---|---|---|
| L1 | Schemes run on separate portals (NSP/State, fellowship, overseas, DBT MIS) with different logins and workflows | §3 [V] | One configurable platform; a scheme is configuration, not a new portal |
| L2 | Eligibility checks are manual and repeated at several levels; reasons are free text | SRC-001 §5.1–5.2 [V] | Deterministic, versioned rule engine with a per-rule explanation and source citation |
| L3 | Long verification and selection cycles | NFST 2025-26: verification extended to Dec 2025, merit list Jul 2026 [V] | Work queues with ageing/SLA, defect loop, dashboards |
| L4 | Merit computation opaque to applicants (NET normalisation dispute) | SRC-006 [V] | Show the score formula, inputs and version to the committee; publishable explanation |
| L5 | Document checks are manual comparisons of uploads with physical copies | SRC-001 §5.1(c), SRC-002 §3.4 [V] | OCR extraction plus mismatch flags for officers (assistive, not authentication) |
| L6 | Fraud risk from fake institutions and misreported data | HP scholarship case, CBI (see literature review) [V, news]; SRC-001 §6.2 requires de-duplication [V] | Integrity module: duplicate and anomaly flags with human review (CAP-18) |
| L7 | Guidance is spread over PDFs and FAQs | §3 [V] | RAG assistant over approved documents, with citations |

## 6. What could not be studied (honest gaps)
Logged-in screens of the portals, internal processing times beyond published notices, State portal variations, and NOS guidelines.
These remain **[A]** and should be validated if the team gets demo access or stakeholder interviews.
