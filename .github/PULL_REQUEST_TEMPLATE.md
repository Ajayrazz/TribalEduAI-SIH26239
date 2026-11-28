## What & why
<!-- Link the issue / TASK-TRACKER item, e.g. "Closes #12 · T2.3". -->

## Module(s) touched
- [ ] web  - [ ] api (module: ___ )  - [ ] ai-service  - [ ] infra / CI  - [ ] docs

## Checklist
- [ ] Tests added/updated; `make test` passes locally
- [ ] API change? Contract updated first in `docs/api/` and reviewed (`make contracts`)
- [ ] DB change? New Flyway migration `V<yyyyMMddHHmmss>__<module>_<desc>.sql` (never edit an applied one)
- [ ] Authorization checked server-side for every new endpoint / object access
- [ ] Critical actions emit audit events
- [ ] No secrets, real applicant data or real documents committed; demo data labelled DEMO
- [ ] No hard-coded scheme policy values (thresholds live in versioned scheme configuration)
- [ ] AI output cannot change application/decision state
- [ ] UI: keyboard + screen-reader friendly, en + hi strings added
- [ ] DECISIONS.md / TASK-TRACKER.md / docs updated if behaviour or architecture changed
