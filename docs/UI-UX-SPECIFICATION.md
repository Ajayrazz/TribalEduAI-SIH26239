# 09 — UI/UX specification
Source: R§9.

## Principles (R§9.1)
Plain applicant-first language · one clear next action per status screen · progressive disclosure · autosave with visible state ·
requirements shown before upload · machine suggestions visually separate from verified facts · accessible forms · mobile-first and low-bandwidth.

## Information architecture (R§9.2)
PUBLIC: Home · Schemes · How to apply · Help/FAQ · Contact
APPLICANT: Dashboard · Profile · Find schemes · Applications · Documents · Notifications · Grievances · Help
OFFICER: Work queue · Assigned · Document review · Eligibility review · Deficiencies · Committee review
ADMIN: Overview · Schemes · Rule versions · Form builder · Users & roles · Reports · Audit · System health
Each role gets its own navigation, and features outside a user's role are never shown.

## Design system (R§9.5), as implemented
- **Tokens** (`apps/web/src/app/globals.css`): deep indigo-blue primary (`oklch(0.42 0.13 262)`, about 7:1 on white), warm neutral
  background, semantic `success`, `warning`, `info` and `destructive` with `*-muted` tints, and a `notice` colour for the DEMO banner.
  Every text/background pair targets WCAG AA.
- **Typography:** Geist, with Noto Sans Devanagari as fallback for Hindi; 16 px base; scalable.
- **Components:** shadcn/ui (Base UI primitives), lucide icons; `StatusChip` always combines text, icon and colour.
- **Focus:** visible 2 px ring on `:focus-visible`; reduced-motion respected; skip-to-content link.
- **Localisation:** routes `/en/...` and `/hi/...`; dictionaries in `src/i18n/dictionaries`; a CI test enforces identical keys.

## Applicant status vocabulary (R§9.4)
Labels and messages follow the table in R§9.4. For example, DEFICIENCY_RAISED is shown as "Action required", and ELIGIBILITY_VERIFIED as "Eligibility checked — not a final award decision".

## Accessibility checklist (R§9.6) and how it is tested
Automated: axe (WCAG 2.1 A/AA tags) on every page, desktop and mobile, in CI (`tests/e2e`). Keyboard: skip-link test.
Manual (Phase 11): screen-reader pass (NVDA, VoiceOver), 200% zoom and reflow, Hindi review by a native speaker.

## Low bandwidth (R§9.7)
Static prerendering of public pages (Cache Components) · self-hosted fonts · no heavy client libraries on public pages · retries with idempotency.
