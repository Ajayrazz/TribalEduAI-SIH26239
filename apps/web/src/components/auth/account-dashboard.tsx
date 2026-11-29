"use client";

import Link from "next/link";
import { buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import type { Dictionary } from "@/i18n/dictionaries";
import type { Locale } from "@/i18n/config";
import { useSession } from "@/lib/session";

export function AccountDashboard({ lang, t, roles }: { lang: Locale; t: Dictionary["account"]; roles: Dictionary["admin"]["roles"] }) {
  const { me, hasRole } = useSession();
  if (!me) return null;
  const isOfficer = me.roles.some((g) => !["APPLICANT", "SYSTEM_ADMIN"].includes(g.role));
  return (
    <div className="space-y-6">
      <p className="text-lg">
        {t.welcome}, <span className="font-medium break-all">{me.email}</span>
        {me.demo && <span className="ml-2 rounded bg-notice px-1.5 text-sm text-notice-foreground">{t.demo}</span>}
      </p>
      <Card>
        <CardHeader><CardTitle>{t.rolesTitle}</CardTitle></CardHeader>
        <CardContent>
          <ul className="space-y-1">
            {me.roles.map((g) => (
              <li key={g.grantId}>
                <span className="font-medium">{roles[g.role]}</span>
                <span className="text-muted-foreground"> · {t.scope}: {g.scopeName ?? t.global}</span>
              </li>
            ))}
          </ul>
        </CardContent>
      </Card>
      <div className="grid gap-4 sm:grid-cols-2">
        {hasRole("APPLICANT") && (
          <Card>
            <CardHeader><CardTitle>{t.applicant.title}</CardTitle><CardDescription>{t.applicant.body}</CardDescription></CardHeader>
            <CardContent><Link href={`/${lang}/profile`} className={buttonVariants()}>{t.applicant.action}</Link></CardContent>
          </Card>
        )}
        {hasRole("SYSTEM_ADMIN") && (
          <Card>
            <CardHeader><CardTitle>{t.admin.title}</CardTitle><CardDescription>{t.admin.body}</CardDescription></CardHeader>
            <CardContent><Link href={`/${lang}/admin/users`} className={buttonVariants()}>{t.admin.action}</Link></CardContent>
          </Card>
        )}
        {hasRole("SCHEME_ADMIN") && (
          <Card>
            <CardHeader><CardTitle>{t.schemeAdmin.title}</CardTitle><CardDescription>{t.schemeAdmin.body}</CardDescription></CardHeader>
            <CardContent><Link href={`/${lang}/admin/schemes`} className={buttonVariants()}>{t.schemeAdmin.action}</Link></CardContent>
          </Card>
        )}
        {isOfficer && !hasRole("SCHEME_ADMIN") && (
          <Card>
            <CardHeader><CardTitle>{t.officer.title}</CardTitle><CardDescription>{t.officer.body}</CardDescription></CardHeader>
          </Card>
        )}
      </div>
    </div>
  );
}
