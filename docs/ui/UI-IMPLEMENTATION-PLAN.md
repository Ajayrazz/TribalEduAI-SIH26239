# UI implementation plan — applying `TribalEduAI UI.pdf`

Status: **awaiting approval** (2026-11-29). Mapping: [UI-DESIGN-REFERENCE.md](UI-DESIGN-REFERENCE.md) · tokens and components:
[DESIGN-SYSTEM.md](DESIGN-SYSTEM.md) · progress: [UI-IMPLEMENTATION-STATUS.md](UI-IMPLEMENTATION-STATUS.md).

## Existing frontend (inspected)

Next.js 16.4 (App Router, `cacheComponents`), React 19, TypeScript, Tailwind 4, shadcn/ui on Base UI, Geist + Noto Sans Devanagari,
dictionaries `en/hi` with a key-parity test, session via `SessionProvider` (`/api/v1/me`), UI guard `RequireAuth` (server enforces RBAC).

Routes today: `/[lang]` home · `/system` · `/register` · `/verify-email` · `/login` · `/forgot-password` · `/reset-password` · `/account` ·
`/profile` · `/admin/users` · `/schemes` · `/schemes/[code]` · `/admin/schemes` · `/admin/schemes/versions/[id]`.

## Principles

1. Restyle in place: same routes, APIs and tests. No new framework, no rebuild, no removal of working features.
2. Screens whose backend does not exist yet are built **with their backend phase**, not as static mock-ups. Until then the navigation item
   is hidden or the screen shows an honest "available in a later release" state.
3. The browser never decides eligibility, status, OCR results or payments. It renders what the API returns.
4. Prototype branding only (UI-DESIGN-REFERENCE §3). DEMO data is labelled.
5. Every step keeps lint, typecheck, unit tests, E2E and axe green, and updates the status file.

## Phases

### UI-1 Foundation (≈ 1–2 days) — can start on approval
- Tokens in `globals.css` (navy, saffron, light-grey page), typography utilities, wider container.
- New shell: `PortalHeader`, role-aware `PrimaryNavigation` (desktop bar + mobile drawer), `DemoStrip`, `PortalFooter`, `PageHeader`.
- Shared components: `StatusBadge` (merges StatusChip + scheme badges), `DashboardStatCard`, `ProfileInformationCard`, `DataTable` skeleton, `Dialog`, `Tabs`.
- Navigation by role (items appear only when the user holds the role **and** the feature exists):
  - Visitor: Home · Explore schemes · Sign in / Register.
  - Applicant: Dashboard · Explore schemes · My profile (+ Eligibility checker, Applications, Deficiencies, Fellowship as phases land).
  - Officers: Dashboard (+ queues with Phase 7).
  - Scheme admin: Dashboard · Scheme management. System admin: Dashboard · Users & roles.

### UI-2 Restyle existing screens (≈ 2–3 days)
- **Home:** navy hero, scheme shortcuts, principles.
- **Student dashboard** (`/account` for applicants): `StudentWelcomeCard` from the profile (community, domicile, institution), profile-completeness
  tile, "Explore schemes" and "Complete profile" actions; an **applications** section that shows an honest empty state until Phase 4.
- **Explore schemes** (PDF p.8): `ScholarshipCard` grid with code badge, Active, EN/HI names, description, benefit box, slots box (only if a cited
  param exists), criteria checklist from the rules, deadline, "View details"; "Apply" shown disabled with "Applications open in the next release".
- **Scheme detail:** `RuleMatrix` + `DocumentChecklist` in the PDF style (keeps sources and verification badges).
- **Profile** (PDF p.11): read-view header and the two information cards, with the edit form beneath. Bank is IFSC + last 4 only; Aadhaar is the declaration only.
- **Scheme administration** (PDF p.3, 6): scheme cards with rule matrix and document pipeline from the latest version, status badges, "Create scheme", "Configure".
- **Auth pages, admin users, system status:** shell and tokens only.

### UI-3 Scheme creation wizard + visual rule builder (≈ 3 days), closes TD-10
- 3-step `SchemeCreationWizard` (PDF p.4–5): Metadata → Rule builder → Document checklist → **Submit for review**.
- Rule builder rows: fact (from a registry of known facts: label, type, unit), operator (filtered by type), threshold or parameter, EN/HI explanation,
  **source ref + section/page**, **verification**; ALL/ANY groups (one nesting level); live validation through `POST /validate`.
- "Advanced JSON" tab keeps the current editor for anything the visual builder cannot express.
- Backend: small additive endpoint to expose the fact registry (no DSL change).

### UI-4 Guided walkthrough (≈ 1 day)
- `GuidedWalkthrough` modal launched from the demo strip. Each step says which DEMO account to use, what to do and what to look for, and has
  "Open this screen". Steps cover only shipped features; later steps appear as their phases land.

### UI-5+ Built together with each backend phase
| UI screen (PDF) | Backend phase | Notes |
|---|---|---|
| Application center + `ApplicationStatusCard`, stepper, audit timeline (p.1) | Phase 4 (applications), Phase 7 (workflow) | Stepper stages come from the application's pinned scheme version |
| Document upload (p.7) | Phase 4 | Real presigned upload, quarantine, size/type checks |
| Eligibility checker (p.9–10) | Phase 6 | New backend preview endpoint; verdict PRELIMINARY; NEEDS_REVIEW shown distinctly |
| Deficiency centre + OCR mismatch panel (p.7) | Phases 5 and 7 | "Review required, AI is advisory"; never auto-reject |
| Officer queues, scrutiny actions | Phase 7 | Jurisdiction-scoped |
| Fellowship dashboard + ledger (p.10–11) | Phase 8 | Entries recorded by authorised staff; no PFMS integration claimed |
| Notifications bell | Phase 10 | Real notification data |
| Analytics | Phase 10 | Aggregates only |

## Testing per phase
Vitest for new components (rule builder ↔ DSL round-trip, StatusBadge, nav visibility by role) · Playwright flows updated for new selectors ·
axe on every page at desktop and mobile · screenshots of each restyled page attached to the status file as evidence.

## Decisions needed before UI-1
1. **Branding (required):** approve prototype branding instead of "Government of India / Ministry of Tribal Affairs" (UI-DESIGN-REFERENCE §3.1).
2. **Persona switcher:** no client-side role toggle; walkthrough + DEMO account chooser (email pre-fill only). Approve?
3. **Order:** UI-1 → UI-2 → UI-3 → UI-4 now, then Phase 4 (applications) with its UI, or interleave?
4. **PDF in repo:** commit `TribalEduAI UI.pdf` to `docs/reference/`? (It shows another prototype's name and URL.)
