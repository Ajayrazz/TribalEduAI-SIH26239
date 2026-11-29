# UI design reference — `TribalEduAI UI.pdf` → TribalEduAI screens

**Source:** `TribalEduAI UI.pdf`, supplied by the team on 2026-11-29: 12 pages of screenshots of a prototype titled "TribalScholar AI"
(hosted at `tribalscholar-ai-chi.vercel.app`). The PDF is the **visual** reference: layout, hierarchy, palette, spacing, components and
interaction patterns. It is **not** a source of policy data, scheme rules, integrations or branding (see §3).
The PDF is not committed to the repository. Store it in `docs/reference/` if the team wants it versioned.

## 1. Screen inventory and mapping

| PDF page(s) | Reference screen | Key elements | TribalEduAI route today | Backend today | Gap |
|---|---|---|---|---|---|
| 1 (top, bottom), 2 (bottom) | **Student dashboard** | Identity header; navy nav bar; welcome panel (name, community, domicile, institute); action-required deficiency banner; application card (declared income, program, documents, eligibility); 6-step lifecycle stepper; services list; audit timeline | `/[lang]/account` (roles + shortcut cards) | `/me`, `/me/profile` ✅; applications ❌ (Phase 4) | Welcome panel and profile summary can be built now; application cards, stepper and timeline need Phase 4/7 data (shown as empty state until then) |
| 2 (top), 6 (bottom) | **Guided walkthrough** modal | Stepper of 7 steps, persona label, "View screen" / "Execute step" | — | n/a | New. Must navigate real routes with real DEMO accounts (no simulated results) |
| 3 (bottom), 6 (top) | **Scheme administration** list | Heading + "Create scholarship scheme"; scheme cards with code, Active badge, rule matrix (numbered rules with operator + threshold), document pipeline with Mandatory badges, "Configure rules" | `/[lang]/admin/schemes` (list + create form) | ✅ Phase 3 API | Restyle as scheme cards showing the published/latest version's rules and documents |
| 3 (top) | Scheme card (second example) | Same as above | same | ✅ | same |
| 4 (bottom) | **Wizard step 1: metadata** | Code, category, names EN/HI, quota, deadline, benefit label, description | create form + version metadata | ✅ | Merge "create scheme" + "new version" metadata into one wizard |
| 4 (top), 5 (bottom) | **Wizard step 2: visual rule builder** | Rows of field / operator / threshold / explanation; ALL vs ANY toggle; add/delete clause | JSON textarea (D-057, TD-10) | ✅ DSL v1.0 + validator | New structured builder generating DSL JSON; must also capture **source citation + verification** per rule (D-028) |
| 5 (top) | **Wizard step 3: document checklist** | Document rows with description and Mandatory checkbox; "Publish scheme to engine" | JSON textarea | ✅ | Structured editor; final action is **Submit for review**, not publish (dual approval, D-051) |
| 7 (top, bottom) | **Deficiency resolution centre** | Application no.; severity; officer remarks; "AI OCR mismatch" panel (declared vs extracted, confidence, REVIEW REQUIRED); upload drop zone; clarification; "Submit corrected document" | — | ❌ (Phases 4, 5, 7) | New; blocked on applications, documents, OCR and workflow |
| 8 (top, bottom), 9 (bottom) | **Scheme directory** | Cards: code, Active, names EN/HI, description, benefit box, slots box, criteria checklist, deadline, "Test eligibility", "Apply" | `/[lang]/schemes` | ✅ Phase 3 | Restyle cards; criteria list from the published rules; slots only when source-cited; Apply disabled until Phase 4 |
| 9 (top), 10 (bottom) | **Eligibility checker** | Left: parameter form (scheme, category, income slider, degree, marks, age); right: verdict badge, per-rule pass cards, explanation, "Proceed to application" | — | ❌ engine is Phase 6 (DSL exists) | New; needs a backend **preliminary evaluation** endpoint; the UI must not compute verdicts |
| 10 (top), 11 (bottom) | **Fellowship post-selection** | Award banner; 4 stat cards; tabs: stipend ledger (cycle, amount, status, PFMS ref, date), progress reports | — | ❌ (Phase 8) | New; ledger entries are recorded by authorised staff; no PFMS/DBT integration exists |
| 11 (top) | **Student profile** (read view) | Identity header card; "Social & tribal identity" card; "Academic & financial DBT profile" card | `/[lang]/profile` (edit form) | ✅ Phase 2 | Add a read-view summary with two cards above or beside the form |
| 12 | **Persona switcher** in account menu | Instant role toggle between student, officer and admin | Account menu (real sign-in) | ✅ real sessions | Not adopted as a client-side toggle (see §3, item 5) |
| all | **Shell** | Gov identity header with logo, "SIH 2026 #SIH26239" badge, language, refresh, notifications bell, user chip; navy nav bar with active pill; orange "Judge mode" strip; navy footer with three columns | header + DEMO banner + footer | — | Rebuild the shell to this pattern |

## 2. Visual language extracted from the PDF

- **Structure:** white identity header → full-width **navy** navigation bar with a filled active pill → optional **orange** strip for demo
  notices → light-grey page → white cards (radius ≈ 8–12 px, 1 px border, very light shadow) → navy footer with an orange top rule.
- **Colour roles:** navy (header bar, primary buttons, panels, numbered rule bullets), orange/saffron (demo strip, highlighted actions,
  current step), green (completed steps, eligible, "Active"), amber (deficiency, review required), red (Mandatory badges, critical), blue (info chips, code badges).
- **Type:** compact sans-serif; page titles ~24–28 px bold; card titles ~16–18 px semibold; small uppercase letter-spaced section labels
  ("DETERMINISTIC RULE MATRIX", "LIFECYCLE VERIFICATION STEPPER"); monospace for codes, operators, thresholds and references.
- **Patterns:** stat tiles (label above value), numbered rule rows with right-aligned `operator value`, badge pills, 6-node horizontal stepper,
  vertical timeline with icon, actor and timestamp, two-column form/verdict layout, modal wizard with 3 tabs, ledger table with status pills.

## 3. What will NOT be copied from the PDF (conflicts with project rules)

| # | Item in the PDF | Why we cannot reproduce it | What we do instead |
|---|---|---|---|
| 1 | "GOVERNMENT OF INDIA \| MINISTRY OF TRIBAL AFFAIRS" header, a government-building emblem, "© 2026 Ministry of Tribal Affairs, Government of India", "Powered by NIC & Digital India" | TribalEduAI is a student prototype. Presenting it as an official Government/MoTA/NIC service would be impersonation and could mislead users | Same layout and colours, but the identity reads **"TribalEduAI · Scholarship & Fellowship Portal for Scheduled Tribe students · SIH 2026 prototype (PS SIH26239), not an official Government service"**; no national emblem or ministry seal; footer credits the team/university |
| 2 | Scheme data: "PMRF-ST-2026 Prime Minister Tribal Fellowship" (100 slots, ₹70,000/month), NFST with income ≤ ₹6,00,000 and deadline 30 Nov 2026, NOS criteria and deadlines | Not in our policy-source register; NFST has **no income criterion** in the official guideline we hold (SRC-002); invented schemes and criteria are forbidden | Cards show only configured, source-cited data from the API; slots shown only when a cited parameter exists (e.g. NFST 750, SRC-002) |
| 3 | "Aadhaar NPCI Verified", "Aadhaar XXXXXXXX8291 linked with DBT PFMS", "Real-time scrutiny status directly from NIC-GovNet", PFMS/DBT references | No authorised Aadhaar, NPCI, PFMS or NIC integration exists (C-10, R§8.6). Simulating them is forbidden | Aadhaar shown as the applicant's **declaration** only; payment ledger shows statuses recorded by authorised staff, labelled DEMO; no external references are invented |
| 4 | "Publish scheme to engine" by one admin | Dual approval is mandatory (D-051) | The wizard ends with **Submit for review**; a second scheme admin publishes |
| 5 | Persona switcher ("instant role toggle") | Would bypass authentication and RBAC | The walkthrough tells the presenter which DEMO account to sign in with for each step; optionally a DEMO-only account chooser that pre-fills the email (password still required) |
| 6 | OCR "95% confidence" mismatch figures, fixed amounts ₹1.80 L vs ₹2.80 L | Fabricated result values | Values come from real AI results (Phase 5) or appear as a labelled DEMO example in the walkthrough only |
| 7 | Eligibility sliders producing an "ELIGIBLE" verdict in the browser | The backend engine is the only source of truth | The checker posts parameters to the backend and renders its per-rule results; labelled **preliminary** |
| 8 | Rule builder with a flat ALL/ANY list and no sources | Our rules carry source citation and verification, and can nest (e.g. PMS-R03 is an OR inside the AND set) | Builder rows add *source ref / section / page* and *verified?* fields; one level of ALL/ANY groups in the visual editor, with "advanced JSON" for deeper nesting |
