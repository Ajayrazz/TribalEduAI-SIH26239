"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { LogIn, LogOut } from "lucide-react";
import { Button, buttonVariants } from "@/components/ui/button";
import type { Dictionary } from "@/i18n/dictionaries";
import type { Locale } from "@/i18n/config";
import { useSession } from "@/lib/session";

/** Sign-in actions, or the signed-in user chip (email + main role) with sign-out. Roles come from the real session (D-060). */
export function AuthMenu({ lang, t, roles }: { lang: Locale; t: Dictionary["nav"]; roles: Dictionary["admin"]["roles"] }) {
  const { me, loading, signOut } = useSession();
  const router = useRouter();
  if (loading) return <span className="h-9 w-24" aria-hidden="true" />;
  if (!me) {
    return (
      <div className="flex items-center gap-1">
        <Link href={`/${lang}/login`} className={buttonVariants({ variant: "ghost" })}>
          <LogIn aria-hidden="true" />{t.signIn}
        </Link>
        <Link href={`/${lang}/register`} className={buttonVariants({ variant: "default" })}>{t.register}</Link>
      </div>
    );
  }
  const role = me.roles[0]?.role;
  return (
    <div className="flex items-center gap-2">
      <Link href={`/${lang}/account`} title={`${t.signedInAs} ${me.email}`}
            className="flex items-center gap-2 rounded-full border bg-card py-1 pr-3 pl-1 hover:bg-muted">
        <span aria-hidden="true" className="grid size-7 place-items-center rounded-full bg-navy text-xs font-bold text-white uppercase">
          {me.email.charAt(0)}
        </span>
        <span className="leading-tight">
          <span className="block max-w-36 truncate text-sm font-medium">{me.email}</span>
          {role && <span className="block text-[0.6875rem] font-semibold uppercase tracking-wide text-muted-foreground">{roles[role]}</span>}
        </span>
      </Link>
      <Button variant="outline" onClick={async () => { await signOut(); router.push(`/${lang}`); }}>
        <LogOut aria-hidden="true" />{t.signOut}
      </Button>
    </div>
  );
}
