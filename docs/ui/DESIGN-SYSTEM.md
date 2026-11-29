# Design system — TribalEduAI (proposed, based on `TribalEduAI UI.pdf`)

Status: **proposed** (2026-11-29). Nothing below is implemented yet; see [UI-IMPLEMENTATION-STATUS.md](UI-IMPLEMENTATION-STATUS.md).
All tokens live in `apps/web/src/app/globals.css` (CSS variables → Tailwind theme). Components never hard-code colours.

## 1. Colour tokens

Values are starting points measured by eye from the PDF; final values are tuned to meet **WCAG 2.1 AA** (4.5:1 text, 3:1 UI) and checked by axe in E2E.

| Token | Role | Proposed value | Replaces today |
|---|---|---|---|
| `--brand-navy` | nav bar, primary buttons, panels, rule bullets | `oklch(0.27 0.06 262)` (≈ #13284a) | `--primary` (lighter blue) |
| `--brand-navy-2` | hover, secondary panels, hero gradient end | `oklch(0.35 0.08 262)` | — |
| `--brand-saffron` | demo strip, highlighted action, current step | `oklch(0.68 0.16 55)` (≈ #e07b20) | `--notice` |
| `--brand-saffron-fg` | text on saffron | `oklch(0.99 0 0)` / dark text where contrast requires | — |
| `--background` | page | `oklch(0.975 0.004 260)` light grey | warm off-white |
| `--card` | cards, header | white | same |
| `--success` / `-muted` | completed, eligible, Active | keep current (AA-verified) | same |
| `--warning` / `-muted` | deficiency, review required, pending | keep current | same |
| `--destructive` / `-muted` | rejected, critical, Mandatory badge | keep (DEF-014 values) | same |
| `--info` / `-muted` | code chips, informational | keep | same |
| `--border`, `--muted-foreground` | lines, metadata | keep | same |

Dark mode is out of scope for the pilot (the PDF is light only); `.dark` tokens stay untouched.

## 2. Typography

- **Font:** keep **Geist** (Latin) + **Noto Sans Devanagari** (Hindi), already self-hosted via `next/font`. They match the PDF's clean
  sans-serif; switching fonts would cost bandwidth and Hindi coverage.
- **Scale:** page title 1.625 rem / 700 · section heading 1.25 rem / 600 · card title 1.0625 rem / 600 · body 0.9375 rem · metadata 0.8125 rem ·
  section label 0.75 rem / 600 uppercase, tracking 0.06em · mono (codes, operators, thresholds, hashes) Geist Mono 0.8125 rem.
- Minimum body size 15 px on mobile; line height 1.5 for body, 1.25 for headings.

## 3. Spacing, shape, elevation

- Container: `max-w-6xl` (≈ 1152 px) for content, nav bar full width. Today's `max-w-5xl` is widened to match the PDF's density.
- Spacing scale: Tailwind 4-px grid; card padding 20–24 px; section gap 24 px.
- Radius: cards 10 px (`--radius: 0.625rem`, unchanged), pills fully rounded, inputs 8 px. No oversized rounding.
- Elevation: 1 px border + `shadow-xs` on cards; modals `shadow-lg`. No glassmorphism; one gradient only (navy hero panel).

## 4. Reusable components (target list)

| Component | Purpose | Builds on |
|---|---|---|
| `GovernmentHeader` → named **`PortalHeader`** | identity row: logo mark, product name, prototype badge, PS badge, language, notifications, user menu | site-header.tsx |
| `PrimaryNavigation` | navy bar, role-aware items, active pill, mobile drawer | new |
| `DemoStrip` | saffron strip with DEMO notice + "Start walkthrough" | demo-banner.tsx |
| `PortalFooter` | navy footer, three columns, honest credits | new |
| `PageHeader` | label chip + title + description + primary action | new |
| `StatusBadge` | text + icon + colour pills (Active, Mandatory, Needs verification…) | status-chip.tsx, scheme-badges.tsx |
| `DashboardStatCard` | label/value/hint tile | new |
| `StudentWelcomeCard` | navy hero with name, community, domicile, institution | new |
| `ScholarshipCard` | directory card | scheme-catalogue.tsx |
| `EligibilityRuleCard` / `RuleMatrix` | numbered rule rows with `operator value`, source, verification | scheme-detail.tsx |
| `DocumentChecklist` | document rows with requirement badge | scheme-detail.tsx |
| `SchemeCreationWizard`, `RuleBuilder`, `DocumentChecklistEditor` | 3-step modal generating DSL JSON | scheme-version-editor.tsx (JSON stays as "advanced") |
| `ApplicationStatusCard`, `ApplicationStepper`, `AuditTimeline` | application summary, stages from the scheme's configured workflow, events | new (Phase 4/7 data) |
| `EligibilityVerdict` | verdict + per-rule PASS/FAIL/NEEDS_REVIEW with explanation | new (Phase 6) |
| `DeficiencyAlert`, `DeficiencyResolutionForm`, `DocumentUpload` | deficiency banner, resolution page, upload drop zone | new (Phases 4/7) |
| `ProfileInformationCard` | label/value card sections | profile-form.tsx |
| `FellowshipSummary`, `DisbursementLedger` | fellowship stats and ledger | new (Phase 8) |
| `DataTable` | sortable, paginated table, stacked rows on mobile | new |
| `NotificationPanel` | bell popover with real notifications | new (Phase 10) |
| `GuidedWalkthrough` | step modal driving real routes | new |
| `Dialog` / `Tabs` | shadcn/Base UI primitives (focus trap, Esc, ARIA) | add via shadcn CLI |

## 5. Accessibility rules (unchanged, enforced)

Status never by colour alone · visible focus ring on navy (`ring-white/80` on dark surfaces) · 44 px touch targets on mobile ·
modals trap focus and close on Esc · tables keep header association; on < 640 px rows become labelled cards · every page passes axe WCAG 2.1 AA in E2E.
