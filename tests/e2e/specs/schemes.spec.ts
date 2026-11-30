import { readFileSync } from "node:fs";
import { join } from "node:path";
import AxeBuilder from "@axe-core/playwright";
import { expect, test, type Cookie, type Page } from "@playwright/test";

/**
 * Phase 3: scheme configuration with dual approval and the public catalogue.
 * Each test publishes its own throwaway "E2E" scheme and retires it afterwards; the seeded Post-Matric DEMO version
 * is never approved by tests (a human must check it against the official guideline).
 */

const DEMO_PASSWORD = process.env.DEMO_ACCOUNT_PASSWORD ?? "";
const ADMIN1 = "scheme.admin1.demo@tribaleduai.test";
const ADMIN2 = "scheme.admin2.demo@tribaleduai.test";
const SEED = JSON.parse(readFileSync(join(__dirname, "../../../apps/api/src/main/resources/demo/schemes/post-matric-st.json"), "utf8"));
const WCAG = ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"];

/**
 * Signs in through the UI once per account per worker, then reuses that session by swapping cookies. This keeps the
 * suite under the API's per-IP login rate limit (all workers share 127.0.0.1) without weakening the limit itself.
 */
const sessions = new Map<string, Cookie[]>();

async function login(page: Page, email: string) {
  await page.context().clearCookies();
  const cached = sessions.get(email);
  if (cached) {
    await page.context().addCookies(cached);
    await page.goto("/en/account");
  } else {
    await page.goto("/en/login");
    await page.getByLabel("Email address").fill(email);
    await page.getByLabel("Password", { exact: true }).fill(DEMO_PASSWORD);
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
  }
  await expect(page).toHaveURL(/\/en\/account$/);
  await expect(page.getByRole("button", { name: "Sign out" })).toBeVisible();
  sessions.set(email, await page.context().cookies());
}

/** JSON command through the page's own session, with the SPA CSRF header (as the web client does). */
async function command(page: Page, method: "POST" | "PUT", path: string, data: unknown) {
  await page.request.get("/api/v1/system/status");
  const token = (await page.context().cookies()).find((c) => c.name === "XSRF-TOKEN")?.value ?? "";
  const res = await page.request.fetch(`/api/v1${path}`, { method, data, headers: { "X-XSRF-TOKEN": decodeURIComponent(token) } });
  expect(res.ok(), `${method} ${path}: ${res.status()} ${await res.text()}`).toBeTruthy();
  return (await res.json()).data;
}

/** scheme.admin1 creates a throwaway scheme from the seed content and submits it for review. */
async function submittedScheme(page: Page): Promise<{ code: string; name: string; versionId: string }> {
  const code = `E2E-${Date.now().toString(36).toUpperCase()}${Math.floor(Math.random() * 1e4)}`;
  const name = `E2E Test Scholarship ${code} (DEMO)`;
  await login(page, ADMIN1);
  const { id } = await command(page, "POST", "/admin/schemes", { ...SEED.scheme, code, nameEn: name });
  const v = await command(page, "POST", `/admin/schemes/${id}/versions`, { academicYear: "2026-27" });
  const { academicYear: _year, ...content } = SEED.version;
  await command(page, "PUT", `/admin/scheme-versions/${v.id}`, { ...content, rowVersion: v.rowVersion });
  await command(page, "POST", `/admin/scheme-versions/${v.id}/submit`, {});
  return { code, name, versionId: v.id };
}

/** Leaves the session valid on the server (so it can be reused) and continues as an anonymous visitor. */
async function asVisitor(page: Page) {
  await page.context().clearCookies();
}

async function axe(page: Page) {
  const r = await new AxeBuilder({ page }).withTags(WCAG).analyze();
  expect(r.violations.map((v) => `${v.id}: ${v.nodes.length}`)).toEqual([]);
}

test.describe("Phase 3 schemes", () => {
  test.skip(!DEMO_PASSWORD, "DEMO_ACCOUNT_PASSWORD not set (run via `make e2e`)");

  test("dual approval in the UI publishes a scheme to the public catalogue; retiring removes it", async ({ page }) => {
    const s = await submittedScheme(page);

    // The author sees the dual-approval warning and cannot approve their own version.
    await page.goto(`/en/admin/schemes/versions/${s.versionId}`);
    await expect(page.getByText("You created or submitted this version")).toBeVisible();
    await page.getByRole("checkbox").check();
    await page.getByRole("button", { name: "Approve and publish" }).click();
    await expect(page.getByText("A different scheme administrator must review this version")).toBeVisible();
    await asVisitor(page);

    // The second scheme admin approves after acknowledging the NEEDS_VERIFICATION items.
    await login(page, ADMIN2);
    await page.getByRole("link", { name: "Manage schemes" }).click();
    await expect(page.getByRole("main").getByRole("heading", { name: "Schemes", exact: true })).toBeVisible();
    await page.getByRole("link", { name: `Open: ${s.code} 2026-27 v1` }).click();
    await expect(page).toHaveURL(new RegExp(`/en/admin/schemes/versions/${s.versionId}$`));
    await expect(page.getByLabel("Review notes")).toBeVisible();
    // Next.js keeps recently visited routes in the DOM as hidden <Activity> trees, so only count visible chips.
    await expect(page.locator("[data-status]:visible")).toHaveAttribute("data-status", "IN_REVIEW");
    await page.getByLabel("Review notes").fill("E2E: checked against SRC-001");
    await page.getByRole("button", { name: "Approve and publish" }).click();
    await expect(page.getByText("Confirm that you reviewed the items marked 'needs verification'")).toBeVisible();
    await page.getByRole("checkbox").check();
    await page.getByRole("button", { name: "Approve and publish" }).click();
    await expect(page.getByText("Published. It is now visible in the public catalogue.")).toBeVisible();
    await expect(page.getByRole("listitem").filter({ hasText: "E2E: checked against SRC-001" })).toBeVisible();
    await axe(page);
    await asVisitor(page);

    // Public catalogue and detail: no sign-in needed.
    await page.goto("/en/schemes");
    await page.getByLabel("Search").fill(s.code);
    await page.getByRole("button", { name: "Apply filters" }).click();
    const card = page.getByRole("listitem").filter({ has: page.getByRole("heading", { name: s.name }) });
    await expect(card).toHaveCount(1);
    await expect(card.getByText("DEMO", { exact: true })).toBeVisible();
    await card.getByRole("link", { name: `View details: ${s.name}` }).click();

    await expect(page.getByRole("heading", { level: 1, name: s.name })).toBeVisible();
    const r07 = page.locator('[data-rule="PMS-R07"]');
    await expect(r07.getByText("Needs verification")).toBeVisible();
    await expect(page.locator('[data-rule="PMS-R03"]').getByText("Verified from source")).toBeVisible();
    await expect(page.locator('[data-rule="PMS-R03"]')).toContainText("SRC-001, section 3.2(c); 3.3 I-IV, p. 3, 5");
    await expect(page.getByText("0a198cda53699cce97f72c59608f63a5d282cee33e591ebb57b4d04b6efedc83")).toBeVisible();
    await expect(page.getByRole("heading", { name: "Verification stages" })).toBeVisible();
    await axe(page);

    // Cleanup: retire (published versions are never deleted).
    await login(page, ADMIN2);
    await command(page, "POST", `/admin/scheme-versions/${s.versionId}/retire`, { notes: "E2E cleanup" });
    const res = await page.request.get(`/api/v1/schemes/${s.code}`);
    expect(res.status()).toBe(404);
  });

  test("seeded Post-Matric DEMO version waits for human review and is not public", async ({ page }) => {
    const pub = await (await page.request.get("/api/v1/schemes")).json();
    expect(pub.data.map((i: { schemeCode: string }) => i.schemeCode)).not.toContain("PMS-ST");
    await login(page, ADMIN2);
    await page.goto("/en/admin/schemes");
    const row = page.locator('[data-scheme="PMS-ST"]');
    await expect(row.getByText("In review", { exact: true })).toBeVisible();
    await axe(page);
  });

  test("returning a version requires notes and sends it back to draft", async ({ page }) => {
    const s = await submittedScheme(page);
    await asVisitor(page);
    await login(page, ADMIN2);
    await page.goto(`/en/admin/schemes/versions/${s.versionId}`);
    await page.getByRole("button", { name: "Return to draft" }).click();
    await expect(page.getByText("Explain what must be corrected.")).toBeVisible();
    await page.getByLabel("Review notes").fill("E2E: Group II stipend differs on p.7");
    await page.getByRole("button", { name: "Return to draft" }).click();
    await expect(page.getByText("Returned to the author.")).toBeVisible();
    await expect(page.locator("[data-status]:visible")).toHaveAttribute("data-status", "DRAFT");
  });

  test("applicants and system admins cannot open scheme configuration", async ({ page }) => {
    await login(page, "applicant.demo@tribaleduai.test");
    await page.goto("/en/admin/schemes");
    await expect(page.getByText("You do not have permission to do this.")).toBeVisible();
    expect((await page.request.get("/api/v1/admin/schemes")).status()).toBe(403);
    await asVisitor(page);
    await login(page, "sysadmin.demo@tribaleduai.test");
    expect((await page.request.get("/api/v1/admin/schemes")).status()).toBe(403);
  });

  for (const path of ["/en/schemes", "/hi/schemes"]) {
    test(`no WCAG 2.1 AA violations on ${path}`, async ({ page }) => {
      await page.goto(path);
      await page.waitForLoadState("networkidle");
      await axe(page);
    });
  }
});

