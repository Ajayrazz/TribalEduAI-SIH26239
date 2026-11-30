# UI implementation status

Legend: ✅ done (restyled, tested, axe clean) · 🟡 in progress · ⏳ planned · ⛔ blocked on backend · 🚫 not adopted (see UI-DESIGN-REFERENCE §3).
Last updated: 2026-11-30 — plan approved (D-058…D-061); **UI-1 foundation done**.

| Screen / element | PDF page | Route | Phase | Status | Evidence |
|---|---|---|---|---|---|
| Tokens, typography, container | all | global | UI-1 | ✅ | `globals.css` brand tokens (contrast computed: navy 15.1:1, active pill 6.2:1, saffron strip 5.6:1); container 6xl; E2E axe 0 violations |
| Portal header, navigation, demo strip, footer | all | layout | UI-1 | ✅ | `components/layout/*`; role-aware nav (3 unit tests); mobile menu; prototype branding (D-059); E2E 44/44 desktop + mobile |
| Home | — | `/[lang]` | UI-2 | ⏳ | — |
| Student dashboard (profile part) | 1–2 | `/[lang]/account` | UI-2 | ⏳ | — |
| Student dashboard (applications, stepper, audit timeline) | 1–2 | `/[lang]/account` | Phase 4/7 | ⛔ applications API | — |
| Explore schemes | 8–9 | `/[lang]/schemes` | UI-2 | ⏳ | — |
| Scheme detail | 8 | `/[lang]/schemes/[code]` | UI-2 | ⏳ | — |
| Student profile (read cards + form) | 11 | `/[lang]/profile` | UI-2 | ⏳ | — |
| Scheme administration list | 3, 6 | `/[lang]/admin/schemes` | UI-2 | ⏳ | — |
| Scheme creation wizard + rule builder + checklist | 4–5 | `/[lang]/admin/schemes` | UI-3 | ⏳ | — |
| Guided walkthrough | 2, 6 | modal | UI-4 | ⏳ | — |
| Eligibility checker | 9–10 | `/[lang]/eligibility` | Phase 6 | ⛔ eligibility engine | — |
| Deficiency resolution + re-upload | 7 | `/[lang]/applications/[id]/deficiencies` | Phase 4/5/7 | ⛔ applications, OCR, workflow | — |
| Fellowship post-selection + ledger | 10–11 | `/[lang]/fellowship` | Phase 8 | ⛔ fellowship module | — |
| Officer queues / scrutiny | — | `/[lang]/officer/...` | Phase 7 | ⛔ workflow | — |
| Notifications bell | all | header | Phase 10 | ⛔ notifications | — |
| Auth pages, admin users, system status (shell only) | — | existing | UI-1/2 | ⏳ | — |
| "Government of India / MoTA" identity, emblem, NIC credits | all | — | — | 🚫 impersonation | UI-DESIGN-REFERENCE §3.1 |
| Persona (role) switcher | 12 | — | — | 🚫 bypasses auth (alternative proposed) | §3.5 |
| Aadhaar/NPCI/PFMS "verified" indicators | 10–11 | — | — | 🚫 no authorised integration | §3.3 |
