"use client";

import { useEffect, type ReactNode } from "react";
import { usePathname, useRouter } from "next/navigation";
import type { Locale } from "@/i18n/config";
import { useSession, type Role } from "@/lib/session";

/**
 * UI guard only: redirects signed-out users to login and hides pages from users without the role.
 * Every API call is authorised on the server regardless (R§7.7: never rely on hidden frontend controls).
 */
export function RequireAuth({ lang, role, forbidden, children }: { lang: Locale; role?: Role; forbidden: string; children: ReactNode }) {
  const { me, loading, hasRole } = useSession();
  const router = useRouter();
  const path = usePathname();
  useEffect(() => {
    if (!loading && !me) router.replace(`/${lang}/login?next=${encodeURIComponent(path)}`);
  }, [loading, me, router, lang, path]);
  if (loading || !me) return <p className="text-muted-foreground" aria-live="polite">…</p>;
  if (role && !hasRole(role)) return <p role="alert" className="text-destructive">{forbidden}</p>;
  return <>{children}</>;
}
