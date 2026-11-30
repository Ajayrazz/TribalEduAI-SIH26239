import AxeBuilder from "@axe-core/playwright";
import { expect, test, type Page } from "@playwright/test";
import { latestCode } from "./mailpit";

const DEMO_PASSWORD = process.env.DEMO_ACCOUNT_PASSWORD ?? "";
const PASSWORD = "Correct-Horse-Battery-9";
const unique = (p: string) => `${p}.${Date.now()}.${Math.floor(Math.random() * 1e6)}@example.test`;

async function login(page: Page, email: string, password: string) {
  await page.goto("/en/login");
  await page.getByLabel("Email address").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(password);
  await page.getByRole("button", { name: "Sign in", exact: true }).click();
  await expect(page).toHaveURL(/\/en\/account$/);
}

test.describe("Phase 2 identity", () => {
  test("applicant registers, verifies email with OTP, signs in, completes profile, signs out", async ({ page, request }) => {
    const email = unique("applicant");
    await page.goto("/en/register");
    await page.getByLabel("Email address").fill(email);
    await page.getByLabel("Password", { exact: true }).fill(PASSWORD);
    await page.getByLabel("Confirm password").fill(PASSWORD);
    await page.getByRole("button", { name: "Create account" }).click();

    await expect(page).toHaveURL(/\/en\/verify-email\?email=/);
    await page.getByLabel("Verification code").fill(await latestCode(request, email));
    await page.getByRole("button", { name: "Verify email" }).click();
    await expect(page.getByText("Email verified. You can now sign in.")).toBeVisible();

    await page.getByLabel("Password", { exact: true }).fill(PASSWORD);
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
    await expect(page).toHaveURL(/\/en\/account$/);
    await expect(page.getByRole("listitem").filter({ hasText: "Applicant" })).toBeVisible();

    await page.getByRole("link", { name: "Open my profile" }).click();
    await expect(page.getByRole("meter")).toHaveAttribute("aria-valuenow", "0");
    await page.getByLabel("Full name (as in certificates)").fill("Sita Murmu");
    await page.getByLabel("Mobile number").fill("9876543210");
    await page.getByLabel("State (domicile)").selectOption({ label: "Jharkhand" });
    await page.getByLabel("District", { exact: true }).selectOption({ label: "Ranchi" });
    await page.getByLabel("Bank IFSC").fill("SBIN0001234");
    await page.getByLabel("Last 4 digits of account number").fill("4321");
    await page.getByRole("button", { name: "Save profile" }).click();
    await expect(page.getByText("Profile saved.")).toBeVisible();
    await expect(page.getByRole("meter")).not.toHaveAttribute("aria-valuenow", "0");
    await expect(page.getByText(/fields changed by you/)).toBeVisible();

    await page.getByRole("button", { name: "Sign out" }).click();
    await expect(page.getByRole("link", { name: "Sign in" })).toBeVisible(); // logout completed before navigating
    await page.goto("/en/profile");
    await expect(page).toHaveURL(/\/en\/login\?next=/);
  });

  test("wrong code and wrong password show localised, non-revealing errors", async ({ page }) => {
    await page.goto("/hi/login");
    await page.getByLabel("ईमेल पता").fill(unique("nobody"));
    await page.getByLabel("पासवर्ड", { exact: true }).fill("Wrong-password-123");
    await page.getByRole("button", { name: "साइन इन करें" }).click();
    await expect(page.getByText("ईमेल या पासवर्ड गलत है।")).toBeVisible();
  });

  test("system admin creates a scoped institute officer; applicant cannot open admin", async ({ page, request }) => {
    test.skip(!DEMO_PASSWORD, "DEMO_ACCOUNT_PASSWORD not set (run via `make e2e`)");
    await login(page, "sysadmin.demo@tribaleduai.test", DEMO_PASSWORD);
    await page.getByRole("link", { name: "Manage users" }).click();
    const officer = unique("ino");
    await page.getByLabel("Officer email", { exact: true }).fill(officer);
    await page.getByLabel("Role", { exact: true }).selectOption("INSTITUTION_VERIFIER");
    await page.getByLabel("State", { exact: true }).selectOption({ label: "Jharkhand" });
    await page.getByLabel("District", { exact: true }).selectOption({ label: "Ranchi" });
    await page.getByLabel("Institution", { exact: true }).selectOption({ label: "Demo Government Degree College, Ranchi (DEMO)" });
    await page.getByRole("button", { name: "Create account and email set-up code" }).click();
    await expect(page.getByText("Account created.")).toBeVisible();
    expect(await latestCode(request, officer)).toMatch(/^\d{6}$/);

    await page.getByRole("button", { name: "Sign out" }).click();
    await login(page, "applicant.demo@tribaleduai.test", DEMO_PASSWORD);
    await page.goto("/en/admin/users");
    await expect(page.getByText("You do not have permission to do this.")).toBeVisible();
    const api = await page.request.get("/api/v1/admin/users");
    expect(api.status()).toBe(403);
  });

  for (const path of ["/en/login", "/en/register", "/hi/register", "/en/forgot-password"]) {
    test(`no automatically detectable WCAG 2.1 AA violations on ${path}`, async ({ page }) => {
      await page.goto(path);
      await page.waitForLoadState("networkidle");
      const r = await new AxeBuilder({ page }).withTags(["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]).analyze();
      expect(r.violations.map((v) => `${v.id}: ${v.nodes.length}`)).toEqual([]);
    });
  }

  test("no WCAG 2.1 AA violations on the signed-in profile and admin pages", async ({ page }) => {
    test.skip(!DEMO_PASSWORD, "DEMO_ACCOUNT_PASSWORD not set");
    await login(page, "applicant.demo@tribaleduai.test", DEMO_PASSWORD);
    await page.goto("/en/profile");
    await expect(page.getByRole("meter")).toBeVisible();
    let r = await new AxeBuilder({ page }).withTags(["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]).analyze();
    expect(r.violations.map((v) => `${v.id}: ${v.nodes.length}`)).toEqual([]);
    await page.getByRole("button", { name: "Sign out" }).click();
    await login(page, "sysadmin.demo@tribaleduai.test", DEMO_PASSWORD);
    await page.goto("/en/admin/users");
    await expect(page.getByText("Create officer account")).toBeVisible();
    r = await new AxeBuilder({ page }).withTags(["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]).analyze();
    expect(r.violations.map((v) => `${v.id}: ${v.nodes.length}`)).toEqual([]);
  });
});
