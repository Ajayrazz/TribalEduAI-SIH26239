"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { LogIn, LogOut, UserRound } from "lucide-react";
import { Button, buttonVariants } from "@/components/ui/button";
import type { Dictionary } from "@/i18n/dictionaries";
import type { Locale } from "@/i18n/config";
import { useSession } from "@/lib/session";

export function AuthMenu({ lang, t }: { lang: Locale; t: Dictionary["nav"] }) {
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
  return (
    <nav aria-label={t.menu} className="flex items-center gap-1">
      <Link href={`/${lang}/account`} className={buttonVariants({ variant: "ghost" })} title={`${t.signedInAs} ${me.email}`}>
        <UserRound aria-hidden="true" />
        <span className="max-w-40 truncate">{t.account}</span>
      </Link>
      <Button variant="outline" onClick={async () => { await signOut(); router.push(`/${lang}`); }}>
        <LogOut aria-hidden="true" />{t.signOut}
      </Button>
    </nav>
  );
}
