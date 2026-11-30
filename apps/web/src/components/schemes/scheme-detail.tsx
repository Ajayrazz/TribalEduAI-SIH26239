"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { ArrowLeft, ExternalLink, FileText } from "lucide-react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { StatusChip } from "@/components/system/status-chip";
import { DemoTag, VerificationBadge } from "@/components/schemes/scheme-badges";
import type { Locale } from "@/i18n/config";
import type { Dictionary } from "@/i18n/dictionaries";
import { ApiError, apiFetch } from "@/lib/api";
import { errorMessage } from "@/lib/errors";
import { citation, formatDate, loc, locCamel, type CatalogueDetail } from "@/lib/schemes";

type T = Dictionary["schemes"];

const TYPE_LABEL: Record<string, string> = { "application/pdf": "PDF", "image/jpeg": "JPEG", "image/png": "PNG" };

/** Public scheme detail: every rule, benefit, document and stage shows its official source and verification state. */
export function SchemeDetail({ lang, code, year, t, e }: { lang: Locale; code: string; year?: string; t: T; e: Dictionary["errors"] }) {
  const [d, setD] = useState<CatalogueDetail | null>(null);
  const [error, setError] = useState<string | null>(null);
  const dt = t.detail;
  const cite = { section: dt.section, page: dt.page };

  useEffect(() => {
    let active = true;
    const qs = year ? `?year=${encodeURIComponent(year)}` : "";
    apiFetch<CatalogueDetail>(`/schemes/${encodeURIComponent(code)}${qs}`)
      .then((r) => active && setD(r))
      .catch((ex) => active && setError(ex instanceof ApiError && ex.status === 404 ? dt.notFound : errorMessage(ex, e)));
    return () => { active = false; };
  }, [code, year, e, dt.notFound]);

  const back = (
    <Link href={`/${lang}/schemes`} className="inline-flex items-center gap-1 text-sm font-medium text-primary underline-offset-4 hover:underline">
      <ArrowLeft aria-hidden="true" className="size-4" />{dt.back}
    </Link>
  );
  if (error) return <div className="space-y-4">{back}<p role="alert" className="text-destructive">{error}</p></div>;
  if (!d) return <p className="text-muted-foreground" aria-live="polite">{t.loading}</p>;

  const i = d.item;
  const params = d.rules.params ?? {};
  return (
    <article className="space-y-6">
      {back}
      <header className="space-y-3 rounded-xl border bg-card p-5 shadow-xs sm:p-6">
        <div className="flex flex-wrap items-center gap-2">
          <StatusChip status={i.availability} label={t.availability[i.availability]} />
          <span className="text-sm text-muted-foreground">
            {t.categories[i.category]} · {t.administeredBy[i.administeredBy]} · {t.academicYear} {i.academicYear} · {dt.version} {i.versionNo}
          </span>
          {i.demo && <DemoTag label={t.demo} />}
        </div>
        <h1 className="text-2xl font-bold tracking-tight text-navy">{locCamel(i, "name", lang)}</h1>
        <p className="text-lg text-muted-foreground">{loc(d.config, "summary", lang)}</p>
        {i.demo && <p className="rounded-lg bg-notice p-3 text-sm text-notice-foreground">{t.demoNotice}</p>}
      </header>

      <div className="grid gap-4 sm:grid-cols-2">
        <Card>
          <CardHeader><CardTitle><h2>{dt.dates}</h2></CardTitle></CardHeader>
          <CardContent className="space-y-1 text-sm">
            <p>{t.opens}: <span className="font-medium">{formatDate(i.opensOn, lang)}</span></p>
            <p>{t.closes}: <span className="font-medium">{formatDate(i.closesOn, lang)}</span></p>
            <p className="pt-2 text-muted-foreground">{dt.applyNote}</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader><CardTitle><h2>{dt.about}</h2></CardTitle></CardHeader>
          <CardContent className="space-y-2 text-sm">
            <p>{lang === "hi" ? d.descriptionHi : d.descriptionEn}</p>
            <p><span className="text-muted-foreground">{dt.owner}:</span> {d.ownerDepartment}</p>
            {loc(d.config, "notes", lang) && <p><span className="text-muted-foreground">{dt.notes}:</span> {loc(d.config, "notes", lang)}</p>}
          </CardContent>
        </Card>
      </div>

      {d.config.benefits && d.config.benefits.length > 0 && (
        <section aria-labelledby="benefits" className="space-y-3">
          <h2 id="benefits" className="text-xl font-semibold text-navy">{dt.benefits}</h2>
          <ul className="divide-y rounded-xl border bg-card">
            {d.config.benefits.map((b, n) => (
              <li key={n} className="space-y-1 p-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h3 className="font-medium">{loc(b, "label", lang)}</h3>
                  <VerificationBadge v={b.verification} t={dt} />
                </div>
                <p>{loc(b, "value", lang)}</p>
                <p className="text-xs text-muted-foreground">{citation(b.source, cite)}</p>
              </li>
            ))}
          </ul>
        </section>
      )}

      <section aria-labelledby="eligibility" className="space-y-3">
        <h2 id="eligibility" className="text-xl font-semibold text-navy">{dt.eligibility}</h2>
        <p className="text-sm text-muted-foreground">{dt.eligibilityIntro}</p>
        <ol className="divide-y rounded-xl border bg-card">
          {d.rules.rules.map((r, n) => {
            const usesUnverified = JSON.stringify(r.expression).match(/"param":"([a-z_0-9]+)"/g)
              ?.some((m) => params[m.slice(9, -1)]?.verification === "NEEDS_VERIFICATION");
            return (
              <li key={r.id} data-rule={r.id} className="flex gap-3 p-4">
                <span aria-hidden="true" className="grid size-6 shrink-0 place-items-center rounded-full bg-navy text-xs font-bold text-white">{n + 1}</span>
                <div className="min-w-0 flex-1 space-y-1">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h3 className="font-medium"><span className="mr-2 font-mono text-xs text-muted-foreground">{r.id}</span>{loc(r, "label", lang)}</h3>
                  <div className="flex flex-wrap gap-1.5">
                    <span className="rounded-full border px-2 py-0.5 text-xs">{r.severity === "MANDATORY" ? dt.mandatory : dt.advisory}</span>
                    <VerificationBadge v={usesUnverified ? "NEEDS_VERIFICATION" : r.verification} t={dt} />
                  </div>
                </div>
                {loc(r, "note", lang) && <p className="text-sm">{dt.notes}: {loc(r, "note", lang)}</p>}
                <p className="text-xs text-muted-foreground">{citation(r.source, cite)}</p>
                </div>
              </li>
            );
          })}
        </ol>
      </section>

      <section aria-labelledby="documents" className="space-y-3">
        <h2 id="documents" className="text-xl font-semibold text-navy">{dt.documents}</h2>
        <ul className="divide-y rounded-xl border bg-card">
          {d.documentRequirements.map((doc) => (
            <li key={doc.code} className="flex gap-3 p-4">
              <FileText aria-hidden="true" className="mt-0.5 size-5 shrink-0 text-muted-foreground" />
              <div className="space-y-1">
                <h3 className="font-medium">{loc(doc, "name", lang)}</h3>
                <p className="flex flex-wrap items-center gap-x-2 gap-y-1 text-sm">
                  <span className={doc.requirement === "REQUIRED" ? "rounded-full bg-destructive-muted px-2 py-0.5 text-xs font-semibold text-destructive"
                    : "rounded-full bg-warning-muted px-2 py-0.5 text-xs font-semibold text-warning"}>
                    {doc.requirement === "REQUIRED" ? dt.required : doc.requirement === "CONDITIONAL" ? dt.conditional : dt.optional}
                  </span>
                  {doc.requirement === "CONDITIONAL" && <span>{loc(doc, "condition", lang)}</span>}
                  <span>{dt.types}: {doc.acceptedTypes.map((x) => TYPE_LABEL[x] ?? x).join(", ")} · {dt.maxSize} {doc.maxSizeMb} MB</span>
                </p>
                <p className="text-xs text-muted-foreground">{citation(doc.source, cite)}</p>
              </div>
            </li>
          ))}
        </ul>
      </section>

      <section aria-labelledby="stages" className="space-y-3">
        <h2 id="stages" className="text-xl font-semibold text-navy">{dt.stages}</h2>
        <ol className="space-y-2">
          {d.workflowStages.map((s, n) => (
            <li key={s.code} className="flex gap-3 rounded-xl border bg-card p-4">
              <span className="grid size-7 shrink-0 place-items-center rounded-full bg-primary text-sm font-semibold text-primary-foreground">{n + 1}</span>
              <div className="space-y-1">
                <h3 className="font-medium">{loc(s, "name", lang)}</h3>
                <p className="text-sm">{s.canReject ? dt.canReject : dt.cannotReject}</p>
                <p className="text-xs text-muted-foreground">{citation(s.source, cite)}</p>
              </div>
            </li>
          ))}
        </ol>
      </section>

      <section aria-labelledby="source" className="space-y-3 rounded-xl border bg-card p-4 text-sm">
        <h2 id="source" className="text-lg font-semibold">{dt.source}</h2>
        <dl className="grid gap-x-4 gap-y-2 sm:grid-cols-[max-content_1fr]">
          <dt className="text-muted-foreground">{dt.sourceRef}</dt><dd>{d.sourceRef ?? "—"}</dd>
          <dt className="text-muted-foreground">{dt.sourceUri}</dt>
          <dd>{d.sourceUri ? <a href={d.sourceUri} target="_blank" rel="noopener noreferrer" className="break-all text-primary underline">{d.sourceUri}</a> : "—"}</dd>
          <dt className="text-muted-foreground">{dt.checksum}</dt><dd className="font-mono text-xs break-all">{d.sourceChecksum ?? "—"}</dd>
          <dt className="text-muted-foreground">{dt.contentHash}</dt><dd className="font-mono text-xs break-all">{d.contentHash}</dd>
          <dt className="text-muted-foreground">{dt.publishedAt}</dt><dd>{formatDate(d.publishedAt, lang)}</dd>
        </dl>
        {d.config.links && d.config.links.length > 0 && (
          <>
            <h3 className="pt-2 font-medium">{dt.links}</h3>
            <ul className="space-y-1">
              {d.config.links.map((l) => (
                <li key={l.url}>
                  <a href={l.url} target="_blank" rel="noopener noreferrer" className="inline-flex items-center gap-1 text-primary underline">
                    {loc(l, "label", lang)}<ExternalLink aria-hidden="true" className="size-3.5" />
                  </a>
                </li>
              ))}
            </ul>
          </>
        )}
      </section>

      {d.otherYears.length > 0 && (
        <section aria-labelledby="other-years" className="space-y-2">
          <h2 id="other-years" className="text-lg font-semibold">{dt.otherYears}</h2>
          <ul className="flex flex-wrap gap-2">
            {d.otherYears.map((o) => (
              <li key={o.versionId}>
                <Link href={`/${lang}/schemes/${encodeURIComponent(o.schemeCode)}?year=${o.academicYear}`} className="text-primary underline">{o.academicYear}</Link>
              </li>
            ))}
          </ul>
        </section>
      )}
    </article>
  );
}
