"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { CalendarDays } from "lucide-react";
import { buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { FormField, inputClass, selectClass } from "@/components/forms/form-field";
import { FormStatus } from "@/components/forms/form-status";
import { StatusChip } from "@/components/system/status-chip";
import { DemoTag } from "@/components/schemes/scheme-badges";
import type { Locale } from "@/i18n/config";
import type { Dictionary } from "@/i18n/dictionaries";
import { apiFetch } from "@/lib/api";
import { errorMessage } from "@/lib/errors";
import { formatDate, locCamel, type CatalogueItem } from "@/lib/schemes";

type T = Dictionary["schemes"];

/** Public catalogue (FR-SCH-01): published scheme versions only; filtering happens on the server. */
export function SchemeCatalogue({ lang, t, e }: { lang: Locale; t: T; e: Dictionary["errors"] }) {
  const [all, setAll] = useState<CatalogueItem[] | null>(null);
  const [items, setItems] = useState<CatalogueItem[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [year, setYear] = useState("");
  const [category, setCategory] = useState("");
  const [availability, setAvailability] = useState("");
  const [q, setQ] = useState("");

  useEffect(() => {
    let active = true;
    apiFetch<CatalogueItem[]>("/schemes")
      .then((r) => { if (active) { setAll(r); setItems(r); } })
      .catch((ex) => active && setError(errorMessage(ex, e)));
    return () => { active = false; };
  }, [e]);

  const years = useMemo(() => [...new Set((all ?? []).map((i) => i.academicYear))].sort().reverse(), [all]);

  async function filter(ev: React.FormEvent) {
    ev.preventDefault();
    setError(null);
    const p = new URLSearchParams({ year, category, availability, q });
    try {
      setItems(await apiFetch<CatalogueItem[]>(`/schemes?${p}`));
    } catch (ex) {
      setError(errorMessage(ex, e));
    }
  }

  return (
    <div className="space-y-6">
      <p className="rounded-lg border border-notice-foreground/20 bg-notice p-3 text-sm text-notice-foreground">{t.demoNotice}</p>
      <FormStatus error={error} />
      <form onSubmit={filter} aria-label={t.filters.title} className="grid gap-3 rounded-xl border bg-card p-4 sm:grid-cols-2 lg:grid-cols-5 lg:items-end">
        <FormField id="f-q" label={t.filters.search}>
          <Input id="f-q" type="search" className={inputClass} value={q} onChange={(x) => setQ(x.target.value)} />
        </FormField>
        <FormField id="f-year" label={t.filters.year}>
          <select id="f-year" className={selectClass} value={year} onChange={(x) => setYear(x.target.value)}>
            <option value="">{t.filters.all}</option>
            {years.map((y) => <option key={y} value={y}>{y}</option>)}
          </select>
        </FormField>
        <FormField id="f-category" label={t.filters.category}>
          <select id="f-category" className={selectClass} value={category} onChange={(x) => setCategory(x.target.value)}>
            <option value="">{t.filters.all}</option>
            {(["SCHOLARSHIP", "FELLOWSHIP"] as const).map((c) => <option key={c} value={c}>{t.categories[c]}</option>)}
          </select>
        </FormField>
        <FormField id="f-availability" label={t.filters.availability}>
          <select id="f-availability" className={selectClass} value={availability} onChange={(x) => setAvailability(x.target.value)}>
            <option value="">{t.filters.all}</option>
            {(["OPEN", "UPCOMING", "CLOSED"] as const).map((a) => <option key={a} value={a}>{t.availability[a]}</option>)}
          </select>
        </FormField>
        <button type="submit" className={buttonVariants({ variant: "outline", size: "lg" })}>{t.filters.apply}</button>
      </form>

      {items === null && !error && <p className="text-muted-foreground" aria-live="polite">{t.loading}</p>}
      {items?.length === 0 && <p className="text-muted-foreground">{t.empty}</p>}
      <ul className="grid gap-4" aria-live="polite">
        {items?.map((i) => (
          <li key={i.versionId}>
            <Card>
              <CardHeader>
                <div className="flex flex-wrap items-center gap-2">
                  <StatusChip status={i.availability} label={t.availability[i.availability]} />
                  <span className="text-sm text-muted-foreground">{t.categories[i.category]} · {i.academicYear}</span>
                  {i.demo && <DemoTag label={t.demo} />}
                </div>
                <CardTitle className="text-lg">
                  <h2>{locCamel(i, "name", lang)}</h2>
                </CardTitle>
                <CardDescription>{(lang === "hi" ? i.summaryHi : i.summaryEn) ?? ""}</CardDescription>
              </CardHeader>
              <CardContent className="flex flex-wrap items-center justify-between gap-3">
                <p className="flex items-center gap-1.5 text-sm">
                  <CalendarDays aria-hidden="true" className="size-4 text-muted-foreground" />
                  {t.opens}: {formatDate(i.opensOn, lang)} · {t.closes}: {formatDate(i.closesOn, lang)}
                </p>
                <div className="flex items-center gap-3">
                  {i.unverifiedRules > 0 && <span className="text-sm text-warning">{i.unverifiedRules} {t.unverifiedCount}</span>}
                  <Link href={`/${lang}/schemes/${encodeURIComponent(i.schemeCode)}?year=${i.academicYear}`} className={buttonVariants()}
                        aria-label={`${t.view}: ${locCamel(i, "name", lang)}`}>
                    {t.view}
                  </Link>
                </div>
              </CardContent>
            </Card>
          </li>
        ))}
      </ul>
    </div>
  );
}
