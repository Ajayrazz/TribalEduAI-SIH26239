# Contributing to TribalEduAI

This is a team project. These rules let several people work on separate modules without integration conflicts.

## Workflow

1. Pick or create an issue (use the **Feature / task** template) that references a TASK-TRACKER ID.
2. Branch from `main`: `feat/<module>-<topic>`, `fix/<module>-<topic>` or `docs/<topic>`. Keep branches short-lived.
3. Use conventional commits: `feat(api/scheme): publish workflow with dual approval`.
4. Open a PR using the template. You need **CI green (`ci-ok`) and one review**. `main` is protected.
5. Update `TASK-TRACKER.md` in the same PR. Record any architectural, policy or security choice in `DECISIONS.md`.

## Module boundaries

- **Backend:** each top-level package under `in.tribaleduai.api` is a module. Other modules may use only its public package.
  `<module>.internal` is private, and `ModuleBoundaryTest` (ArchUnit) fails the build on violations or cycles.
  `shared` must not depend on any feature module.
- **AI service:** reachable only through REST (`docs/api/ai-service.openapi.json`). It never writes application or decision state.
- **Frontend:** talks to the API only through `/api/v1/*` via `src/lib/api.ts`. It never calls the AI service directly.

## API contracts first (D-027)

1. Change the contract in `docs/api/` in its own PR (or first commit) and get it reviewed by the consumer team.
2. Implement it. `make contracts` must pass: the running services must match the committed documents.
3. After an intentional change, regenerate with `scripts/check-contracts.sh --update` and commit the diff.

## Database migrations

- Flyway file name: `V<yyyyMMddHHmmss>__<module>_<description>.sql`, under `apps/api/src/main/resources/db/migration`.
  Timestamps keep parallel branches from colliding.
- Never edit a migration that has been merged. Add a new one instead.
- Use UUID primary keys, `TIMESTAMPTZ` (UTC), CHECK constraints for enums, and integer minor units for money.

## Non-negotiables (from the report and the master prompt)

- **No secrets** in git. `.env` is git-ignored, and CI runs gitleaks on every push.
- **No real applicant data or real documents** anywhere. Demo data is synthetic and labelled DEMO.
- **No hard-coded scheme policy.** Thresholds live in versioned scheme configuration with an official source reference.
  An unverifiable value is marked `NEEDS_VERIFICATION` (D-028).
- **AI never decides.** AI output is evidence for human review only.
- **Authorise on the server** for every object access, and audit every critical action.
- **Accessibility:** keyboard-operable, labelled, never colour alone, and every string in both `en` and `hi`.

## Local setup per module

See `docs/setup/` for each module: [api](docs/setup/api.md), [web](docs/setup/web.md),
[ai-service](docs/setup/ai-service.md), [infra](docs/setup/infra.md).
