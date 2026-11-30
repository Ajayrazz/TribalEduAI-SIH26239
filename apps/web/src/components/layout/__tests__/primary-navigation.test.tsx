import { cleanup, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import en from "@/i18n/dictionaries/en.json";
import type { Role } from "@/lib/session";
import { PrimaryNavigation } from "../primary-navigation";

let session: { me: object | null; roles: Role[] } = { me: null, roles: [] };
vi.mock("next/navigation", () => ({ usePathname: () => "/en/schemes" }));
vi.mock("@/lib/session", () => ({
  useSession: () => ({ me: session.me, hasRole: (r: Role) => session.roles.includes(r) }),
}));

const links = () => screen.getAllByRole("link").map((a) => a.textContent);

describe("PrimaryNavigation", () => {
  beforeEach(() => { session = { me: null, roles: [] }; });
  afterEach(cleanup);

  it("shows only public items to visitors and marks the current page", () => {
    render(<PrimaryNavigation lang="en" t={en.nav} />);
    expect(links()).toEqual(["Home", "Explore schemes"]);
    expect(screen.getByRole("link", { name: "Explore schemes" }).getAttribute("aria-current")).toBe("page");
  });

  it("shows applicant items only to applicants", () => {
    session = { me: {}, roles: ["APPLICANT"] };
    render(<PrimaryNavigation lang="en" t={en.nav} />);
    expect(links()).toEqual(["Home", "Dashboard", "Explore schemes", "My profile"]);
  });

  it("shows administration items by role, never to other roles", () => {
    session = { me: {}, roles: ["SCHEME_ADMIN"] };
    const { unmount } = render(<PrimaryNavigation lang="en" t={en.nav} />);
    expect(links()).toContain("Scheme management");
    expect(links()).not.toContain("Users & roles");
    unmount();
    session = { me: {}, roles: ["SYSTEM_ADMIN"] };
    render(<PrimaryNavigation lang="en" t={en.nav} />);
    expect(links()).toContain("Users & roles");
    expect(links()).not.toContain("Scheme management");
    expect(links()).not.toContain("My profile");
  });
});
