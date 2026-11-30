"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { ArrowRight, BookOpen, FileText, GraduationCap, UserRound } from "lucide-react";
import { buttonVariants } from "@/components/ui/button";
import { PageHeader } from "@/components/layout/page-header";
import { StatCard } from "@/components/portal/stat-card";
import type { Dictionary } from "@/i18n/dictionaries";
import type { Locale } from "@/i18n/config";
import { apiFetch } from "@/lib/api";
import type { CatalogueItem } from "@/lib/schemes";
import { useSession } from "@/lib/session";
import { cn } from "@/lib/utils";

type T = Dictionary["account"];
type Profile = {
  fullName: string | null; stCommunity: string | null; stateName: string | null; districtName: string | null;
  institutionName: string | null; completenessPercent: number;
};

/** Role-aware dashboard. The applicant view follows the reference design (welcome panel, stat tiles, services); data is real. */
export function AccountDashboard({ lang, t, roles }: { lang: Locale; t: T; roles: Dictionary["admin"]["roles"] }) {
  const { me, hasRole } = useSession();
  if (!me) return null;
  const isOfficer = me.roles.some((g) => !["APPLICANT", "SYSTEM_ADMIN", "SCHEME_ADMIN"].includes(g.role));
  const applicant = hasRole("APPLICANT");
  return (
    <div className="space-y-6">
      {applicant ? <StudentDashboard lang={lang} t={t} /> : (
        <PageHeader label={t.label} title={`${t.welcome}, ${me.email}`} description={t.intro} />
      )}
      {me.demo && <p className="text-sm"><span className="rounded bg-notice px-1.5 font-medium text-notice-foreground">{t.demo}</span></p>}

      <section aria-labelledby="roles" className="rounded-xl border bg-card p-5 shadow-xs">
        <h2 id="roles" className="font-semibold text-navy">{t.rolesTitle}</h2>
        <ul className="mt-3 space-y-1">
          {me.roles.map((g) => (
            <li key={g.grantId}>
              <span className="font-medium">{roles[g.role]}</span>
              <span className="text-muted-foreground"> · {t.scope}: {g.scopeName ?? t.global}</span>
            </li>
          ))}
        </ul>
      </section>

      <div className="grid gap-4 sm:grid-cols-2">
        {hasRole("SYSTEM_ADMIN") && <TaskCard title={t.admin.title} body={t.admin.body} href={`/${lang}/admin/users`} action={t.admin.action} />}
        {hasRole("SCHEME_ADMIN") && <TaskCard title={t.schemeAdmin.title} body={t.schemeAdmin.body} href={`/${lang}/admin/schemes`} action={t.schemeAdmin.action} />}
        {isOfficer && (
          <section className="rounded-xl border bg-card p-5 shadow-xs">
            <h2 className="font-semibold text-navy">{t.officer.title}</h2>
            <p className="mt-1 text-sm text-muted-foreground">{t.officer.body}</p>
          </section>
        )}
      </div>
    </div>
  );
}

function TaskCard({ title, body, href, action }: { title: string; body: string; href: string; action: string }) {
  return (
    <section className="flex flex-col gap-3 rounded-xl border bg-card p-5 shadow-xs">
      <h2 className="font-semibold text-navy">{title}</h2>
      <p className="text-sm text-muted-foreground">{body}</p>
      <div><Link href={href} className={buttonVariants()}>{action}</Link></div>
    </section>
  );
}

function StudentDashboard({ lang, t }: { lang: Locale; t: T }) {
  const s = t.student;
  const { me } = useSession();
  const [profile, setProfile] = useState<Profile | null>(null);
  const [schemes, setSchemes] = useState<number | null>(null);

  useEffect(() => {
    let active = true;
    apiFetch<Profile>("/me/profile").then((p) => active && setProfile(p)).catch(() => undefined);
    apiFetch<CatalogueItem[]>("/schemes").then((r) => active && setSchemes(r.length)).catch(() => undefined);
    return () => { active = false; };
  }, []);

  const domicile = [profile?.districtName, profile?.stateName].filter(Boolean).join(", ");
  const facts = [
    { k: s.community, v: profile?.stCommunity },
    { k: s.domicile, v: domicile },
    { k: s.institution, v: profile?.institutionName },
  ];

  return (
    <>
      <section className="surface-dark relative overflow-hidden rounded-2xl bg-gradient-to-br from-navy to-navy-2 p-6 text-white shadow-sm sm:p-8">
        <GraduationCap aria-hidden="true" className="pointer-events-none absolute -right-6 -bottom-8 size-48 text-white/5" />
        <p className="inline-flex rounded bg-white/15 px-2 py-0.5 text-xs font-semibold">{s.label}</p>
        <h1 className="mt-3 text-2xl font-bold tracking-tight [overflow-wrap:anywhere] sm:text-3xl">
          {t.welcome}, {profile?.fullName || me?.email}
        </h1>
        <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 text-sm text-white/85">
          {facts.map((f) => (
            <div key={f.k} className="flex gap-1">
              <dt>{f.k}:</dt>
              <dd className="font-semibold text-white">{f.v || <span className="font-normal text-white/70">{s.notProvided}</span>}</dd>
            </div>
          ))}
        </dl>
        <div className="mt-5 flex flex-wrap gap-3">
          <Link href={`/${lang}/schemes`} className={cn(buttonVariants(), "bg-white text-navy hover:bg-white/90")}>{s.explore}</Link>
          <Link href={`/${lang}/profile`} className={cn(buttonVariants({ variant: "outline" }), "border-white/60 bg-transparent text-white hover:bg-white/10 hover:text-white")}>
            {t.applicant.action}
          </Link>
        </div>
      </section>

      <div className="grid gap-4 sm:grid-cols-3">
        <StatCard label={s.statProfile} value={profile ? `${profile.completenessPercent}%` : "…"} icon={<UserRound aria-hidden="true" className="size-3.5" />} />
        <StatCard label={s.statSchemes} value={schemes ?? "…"} icon={<BookOpen aria-hidden="true" className="size-3.5" />} />
        <StatCard label={s.statApplications} value={s.statApplicationsValue} hint={s.statApplicationsHint} icon={<FileText aria-hidden="true" className="size-3.5" />} />
      </div>

      <div className="grid gap-4 lg:grid-cols-[1fr_2fr]">
        <section aria-labelledby="services" className="rounded-xl border bg-card p-5 shadow-xs">
          <h2 id="services" className="font-semibold text-navy">{s.servicesTitle}</h2>
          <ul className="mt-3 space-y-2">
            <Service href={`/${lang}/schemes`} title={s.exploreTitle} body={s.exploreBody} />
            <Service href={`/${lang}/profile`} title={s.profileTitle} body={s.profileBody} />
          </ul>
        </section>
        <section aria-labelledby="applications" className="rounded-xl border bg-card p-5 shadow-xs">
          <h2 id="applications" className="font-semibold text-navy">{s.applicationsTitle}</h2>
          <p className="mt-3 rounded-lg border border-dashed p-4 text-sm text-muted-foreground">{s.applicationsEmpty}</p>
        </section>
      </div>
    </>
  );
}

function Service({ href, title, body }: { href: string; title: string; body: string }) {
  return (
    <li>
      <Link href={href} className="flex items-center justify-between gap-3 rounded-lg border p-3 hover:bg-muted">
        <span>
          <span className="block text-sm font-semibold">{title}</span>
          <span className="block text-xs text-muted-foreground">{body}</span>
        </span>
        <ArrowRight aria-hidden="true" className="size-4 shrink-0 text-muted-foreground" />
      </Link>
    </li>
  );
}
