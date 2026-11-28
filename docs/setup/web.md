# Setup — Web (`apps/web`)
**Stack:** Next.js 16.4 (App Router, Cache Components), React 19, TypeScript, Tailwind CSS 4, shadcn/ui (Base UI), Vitest.

> Next.js 16.4 has breaking changes compared with earlier versions. Read `apps/web/AGENTS.md` and the bundled docs in
> `node_modules/next/dist/docs/` before using an unfamiliar API.

```bash
cd apps/web
npm ci
API_INTERNAL_URL=http://localhost:8080 npm run dev   # http://localhost:3000 (proxies /api/* to the API)
npm run lint && npm run typecheck && npm test
```
- Routes live under `src/app/[lang]/` (`en`, `hi`); `src/proxy.ts` redirects locale-less URLs.
- Strings go in `src/i18n/dictionaries/{en,hi}.json`. Both files must have the same keys (a unit test enforces this).
- Call the API only through `src/lib/api.ts` (same origin, CSRF header handled automatically).
- Add UI primitives with `npx shadcn@latest add <component>`. Status must always be text, icon and colour (`StatusChip`).
- `API_INTERNAL_URL` is baked in at **build** time (standalone output). The Docker build passes `http://api:8080`.
