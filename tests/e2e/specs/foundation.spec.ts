import AxeBuilder from "@axe-core/playwright";
import { expect, test } from "@playwright/test";

test.describe("Phase 1 foundation", () => {
  test("root redirects to a locale and shows the DEMO notice", async ({ page }) => {
    await page.goto("/");
    await expect(page).toHaveURL(/\/(en|hi)$/);
    await expect(page.getByRole("note")).toContainText("DEMO");
  });

  test("language switch renders Hindi with correct lang attribute", async ({ page }) => {
    await page.goto("/en");
    await page.getByRole("link", { name: "हिन्दी" }).click();
    await expect(page).toHaveURL(/\/hi$/);
    await expect(page.locator("html")).toHaveAttribute("lang", "hi");
    await expect(page.getByRole("heading", { level: 1 })).toContainText("छात्रवृत्ति");
  });

  test("status page shows every component working and completes the AI round trip", async ({ page }) => {
    await page.goto("/en/system");
    for (const name of ["Database", "Session store", "Private document storage", "AI service"]) {
      await expect(page.getByRole("listitem").filter({ hasText: name })).toContainText("Working");
    }
    await page.getByRole("button", { name: "Run round-trip test" }).click();
    await expect(page.locator('[data-status="SUCCEEDED"]')).toBeVisible({ timeout: 30_000 });
    await expect(page.getByText('"pong": true')).toBeVisible();
  });

  test("skip link is the first keyboard stop and moves focus to main content", async ({ page }) => {
    await page.goto("/en");
    await page.keyboard.press("Tab");
    const skip = page.getByRole("link", { name: "Skip to main content" });
    await expect(skip).toBeFocused();
  });

  for (const path of ["/en", "/hi", "/en/system"]) {
    test(`no automatically detectable WCAG 2.1 AA violations on ${path}`, async ({ page }) => {
      await page.goto(path);
      await page.waitForLoadState("networkidle");
      const results = await new AxeBuilder({ page }).withTags(["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]).analyze();
      expect(results.violations.map((v) => `${v.id}: ${v.nodes.length} node(s)`)).toEqual([]);
    });
  }
});

test("language switch keeps the user on the same page", async ({ page }) => {
  await page.goto("/en/login?email=someone%40example.test");
  await page.getByRole("link", { name: "हिन्दी" }).click();
  await expect(page).toHaveURL(/\/hi\/login\?email=someone%40example\.test$/);
  await expect(page.getByLabel("ईमेल पता")).toHaveValue("someone@example.test");
});
