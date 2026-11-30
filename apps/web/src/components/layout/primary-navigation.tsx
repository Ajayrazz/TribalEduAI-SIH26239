"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useState } from "react";
import { Menu, X } from "lucide-react";
import type { Locale } from "@/i18n/config";
import type { Dictionary } from "@/i18n/dictionaries";
import { cn } from "@/lib/utils";
import { useSession, type Role } from "@/lib/session";

type T = Dictionary["nav"];
type Item = { href: string; label: string; show: (has: (r: Role) => boolean, signedIn: boolean) => boolean; exact?: boolean };

/**
 * Navy navigation bar with role-aware items (docs/ui/UI-IMPLEMENTATION-PLAN.md, UI-1). Items appear only when the user holds the
 * role AND the feature exists. This hides navigation only; the API authorises every request regardless (R§7.7).
 */
export function PrimaryNavigation({ lang, t }: { lang: Locale; t: T }) {
  const { me, hasRole } = useSession();
  const path = usePathname() ?? "";
  const [open, setOpen] = useState(false);
  const items: Item[] = [
    { href: "", label: t.home, show: () => true, exact: true },
    { href: "/account", label: t.dashboard, show: (_h, s) => s },
    { href: "/schemes", label: t.exploreSchemes, show: () => true },
    { href: "/profile", label: t.myProfile, show: (h) => h("APPLICANT") },
    { href: "/admin/schemes", label: t.schemeManagement, show: (h) => h("SCHEME_ADMIN") },
    { href: "/admin/users", label: t.usersRoles, show: (h) => h("SYSTEM_ADMIN") },
  ];
  const visible = items.filter((i) => i.show(hasRole, !!me));
  const isActive = (i: Item) => {
    const full = `/${lang}${i.href}`;
    return i.exact ? path === full : path === full || path.startsWith(`${full}/`);
  };

  return (
    <nav aria-label={t.primary} className="surface-dark bg-navy text-white">
      <div className="mx-auto max-w-6xl px-4 sm:px-6">
        <button type="button" className="flex min-h-11 items-center gap-2 py-2 text-sm font-medium md:hidden"
                aria-expanded={open} aria-controls="primary-nav-list" onClick={() => setOpen(!open)}>
          {open ? <X aria-hidden="true" className="size-5" /> : <Menu aria-hidden="true" className="size-5" />}
          {open ? t.closeMenu : t.openMenu}
        </button>
        <ul id="primary-nav-list" className={cn("flex-col gap-1 pb-3 md:flex md:flex-row md:items-center md:gap-1 md:py-1.5", open ? "flex" : "hidden")}>
          {visible.map((i) => {
            const active = isActive(i);
            return (
              <li key={i.href}>
                <Link href={`/${lang}${i.href}`} aria-current={active ? "page" : undefined} onClick={() => setOpen(false)}
                      className={cn("flex min-h-11 items-center rounded-md px-3 text-sm font-medium md:min-h-9",
                        active ? "bg-nav-active text-white" : "text-white/90 hover:bg-white/10 hover:text-white")}>
                  {i.label}
                </Link>
              </li>
            );
          })}
        </ul>
      </div>
    </nav>
  );
}
