"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { AlertTriangle, Award, CalendarDays, CircleCheck } from "lucide-react";
import { buttonVariants } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { FormField, inputClass, selectClass } from "@/components/forms/form-field";
import { FormStatus } from "@/components/forms/form-status";
import { StatusChip } from "@/components/system/status-chip";
import { DemoTag } from "@/components/schemes/scheme-badges";
import type { Locale } from "@/i18n/config";
import type { Dictionary } from "@/i18n/dictionaries";
import { apiFetch } from "@/lib/api";
import { errorMessage } from "@/lib/errors";
import { formatDate, loc, locCamel, type CatalogueItem } from "@/lib/schemes";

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
      <ul className="grid gap-5 md:grid-cols-2" aria-live="polite">
        {items?.map((i) => <SchemeCard key={i.versionId} i={i} lang={lang} t={t} />)}
      </ul>
    </div>
  );
}

/** Directory card (reference design p.8). Criteria and benefit come from the published version; nothing is hard-coded. */
function SchemeCard({ i, lang, t }: { i: CatalogueItem; lang: Locale; t: T }) {
  const name = locCamel(i, "name", lang);
  const otherName = lang === "hi" ? i.nameEn : i.nameHi;
  const shown = i.criteria.slice(0, 5);
  return (
    <li className="flex flex-col rounded-xl border bg-card shadow-xs">
      <div className="flex-1 space-y-4 p-5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex flex-wrap items-center gap-2">
            <span className="rounded bg-info-muted px-1.5 py-0.5 font-mono text-xs font-semibold text-info">{i.schemeCode}</span>
            {i.demo && <DemoTag label={t.demo} />}
          </div>
          <StatusChip status={i.availability} label={t.availability[i.availability]} />
        </div>
        <div className="flex gap-3">
          <span className="grid size-10 shrink-0 place-items-center rounded-lg bg-navy text-white"><Award aria-hidden="true" className="size-5" /></span>
          <div>
            <h2 className="text-lg leading-snug font-semibold text-navy">{name}</h2>
            <p lang={lang === "hi" ? "en" : "hi"} className="text-xs text-muted-foreground">{otherName}</p>
          </div>
        </div>
        <p className="text-sm text-muted-foreground">{(lang === "hi" ? i.summaryHi : i.summaryEn) ?? ""}</p>
        <div className="grid gap-3 sm:grid-cols-2">
          <div className="rounded-lg border p-3">
            <p className="text-xs text-muted-foreground">{t.benefit}</p>
            {i.benefit ? (
              <>
                <p className="text-sm font-semibold">{loc(i.benefit, "label", lang)}</p>
                <p className="line-clamp-3 text-sm" title={loc(i.benefit, "value", lang)}>{loc(i.benefit, "value", lang)}</p>
              </>
            ) : <p className="text-sm">—</p>}
          </div>
          <div className="rounded-lg border p-3">
            <p className="text-xs text-muted-foreground">{t.academicYear}</p>
            <p className="text-sm font-semibold">{i.academicYear} · {t.categories[i.category]}</p>
          </div>
        </div>
        {shown.length > 0 && (
          <div>
            <p className="text-xs font-semibold tracking-wider text-muted-foreground uppercase">{t.criteria}</p>
            <ul className="mt-2 space-y-1.5">
              {shown.map((c) => (
                <li key={c.id} className="flex gap-2 text-sm">
                  {c.verification === "VERIFIED_FROM_SOURCE"
                    ? <CircleCheck aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-navy" />
                    : <AlertTriangle aria-label={t.detail.needsVerification} className="mt-0.5 size-4 shrink-0 text-warning" />}
                  <span>{lang === "hi" ? c.labelHi : c.labelEn}</span>
                </li>
              ))}
            </ul>
            {i.criteria.length > shown.length && <p className="mt-1 text-xs text-muted-foreground">+{i.criteria.length - shown.length} {t.moreCriteria}</p>}
          </div>
        )}
        <p className="flex items-center gap-2 rounded-lg bg-warning-muted px-3 py-2 text-sm text-warning">
          <CalendarDays aria-hidden="true" className="size-4 shrink-0" />
          <span><span className="font-medium">{t.opens}:</span> {formatDate(i.opensOn, lang)} · <span className="font-medium">{t.closes}:</span> {formatDate(i.closesOn, lang)}</span>
        </p>
      </div>
      <div className="flex flex-wrap items-center justify-between gap-3 border-t p-4">
        <button type="button" disabled className={buttonVariants({ variant: "outline" })}>{t.applySoon}</button>
        <Link href={`/${lang}/schemes/${encodeURIComponent(i.schemeCode)}?year=${i.academicYear}`} className={buttonVariants()}
              aria-label={`${t.view}: ${name}`}>
          {t.view}
        </Link>
      </div>
    </li>
  );
}
