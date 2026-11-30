"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { Button, buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { FormField, inputClass, selectClass } from "@/components/forms/form-field";
import { FormStatus } from "@/components/forms/form-status";
import { Award, FileText } from "lucide-react";
import { StatusChip } from "@/components/system/status-chip";
import { DemoTag } from "@/components/schemes/scheme-badges";
import type { Locale } from "@/i18n/config";
import type { Dictionary } from "@/i18n/dictionaries";
import { apiFetch, apiPost } from "@/lib/api";
import { errorMessage } from "@/lib/errors";
import { loc, locCamel, type DocumentRequirement, type RuleSet, type SchemeSummary, type VersionView } from "@/lib/schemes";

type T = Dictionary["schemeAdmin"];
const textareaClass = "min-h-20 w-full rounded-lg border border-input bg-background px-2.5 py-2 text-base outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50";

const EMPTY = { code: "", nameEn: "", nameHi: "", descriptionEn: "", descriptionHi: "", category: "SCHOLARSHIP", administeredBy: "STATE", ownerDepartment: "" };

/** Scheme list with versions, scheme creation and new-version creation (SCHEME_ADMIN). */
export function AdminSchemes({ lang, t, s, e }: { lang: Locale; t: T; s: Dictionary["schemes"]; e: Dictionary["errors"] }) {
  const router = useRouter();
  const [schemes, setSchemes] = useState<SchemeSummary[] | null>(null);
  const [status, setStatus] = useState<{ error?: string | null; success?: string | null }>({});
  const [form, setForm] = useState(EMPTY);
  const [years, setYears] = useState<Record<string, string>>({});
  const [filter, setFilter] = useState("");

  const load = useCallback(async () => setSchemes(await apiFetch<SchemeSummary[]>("/admin/schemes")), []);

  useEffect(() => {
    let active = true;
    apiFetch<SchemeSummary[]>("/admin/schemes")
      .then((r) => active && setSchemes(r))
      .catch((ex) => active && setStatus({ error: errorMessage(ex, e) }));
    return () => { active = false; };
  }, [e]);

  async function create(ev: React.FormEvent) {
    ev.preventDefault();
    setStatus({});
    try {
      await apiPost("/admin/schemes", form);
      setForm(EMPTY);
      setStatus({ success: t.created });
      await load();
    } catch (ex) {
      setStatus({ error: errorMessage(ex, e) });
    }
  }

  async function newVersion(sc: SchemeSummary, copy: boolean) {
    setStatus({});
    const latest = sc.versions[0];
    try {
      const v = await apiPost<VersionView>(`/admin/schemes/${sc.id}/versions`, {
        academicYear: years[sc.id] || latest?.academicYear || "2026-27",
        copyFromVersionId: copy && latest ? latest.id : null,
      });
      router.push(`/${lang}/admin/schemes/versions/${v.id}`);
    } catch (ex) {
      setStatus({ error: errorMessage(ex, e) });
    }
  }

  const set = (k: keyof typeof EMPTY) => (x: React.ChangeEvent<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>) =>
    setForm({ ...form, [k]: x.target.value });

  return (
    <div className="space-y-6">
      <p className="rounded-lg border bg-info-muted p-3 text-sm text-info">{t.dualApproval}</p>
      <FormStatus error={status.error} success={status.success} />

      <Card>
        <CardHeader><CardTitle><h2>{t.listTitle}</h2></CardTitle></CardHeader>
        <CardContent>
          {schemes === null && !status.error && <p className="text-muted-foreground">{t.loading}</p>}
          {schemes?.length === 0 && <p className="text-muted-foreground">{t.empty}</p>}
          {schemes && schemes.length > 3 && (
            <div className="mb-4 max-w-sm">
              <FormField id="scheme-filter" label={t.filter}>
                <Input id="scheme-filter" type="search" className={inputClass} value={filter} onChange={(x) => setFilter(x.target.value)} />
              </FormField>
            </div>
          )}
          <ul className="space-y-5">
            {schemes?.filter((sc) => !filter || `${sc.code} ${sc.nameEn} ${sc.nameHi}`.toLowerCase().includes(filter.toLowerCase())).map((sc) => (
              <li key={sc.id} data-scheme={sc.code} className="space-y-4 rounded-xl border p-4 sm:p-5">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="rounded bg-info-muted px-1.5 py-0.5 font-mono text-xs font-semibold text-info">{sc.code}</span>
                  {sc.demo && <DemoTag label={s.demo} />}
                </div>
                <div className="flex gap-3">
                  <span className="grid size-10 shrink-0 place-items-center rounded-lg bg-navy text-white"><Award aria-hidden="true" className="size-5" /></span>
                  <div>
                    <h3 className="text-lg leading-snug font-semibold text-navy">{locCamel(sc, "name", lang)}</h3>
                    <p lang={lang === "hi" ? "en" : "hi"} className="text-xs text-muted-foreground">{lang === "hi" ? sc.nameEn : sc.nameHi}</p>
                  </div>
                </div>
                {sc.versions[0] ? (
                  <LazyContent versionId={sc.versions[0].id} lang={lang} t={t} nv={s.detail.needsVerification} />
                ) : <p className="text-sm text-muted-foreground">{t.noVersion}</p>}
                <p className="text-xs font-semibold tracking-wider text-muted-foreground uppercase">{t.versions}</p>
                <ul className="space-y-1.5">
                  {sc.versions.map((v) => (
                    <li key={v.id} className="flex flex-wrap items-center gap-2 text-sm">
                      <span>{v.academicYear} · v{v.versionNo}</span>
                      <StatusChip status={v.status} label={t.statuses[v.status]} />
                      <Link href={`/${lang}/admin/schemes/versions/${v.id}`} className="font-medium text-primary underline"
                            aria-label={`${t.open}: ${sc.code} ${v.academicYear} v${v.versionNo}`}>
                        {t.open}
                      </Link>
                    </li>
                  ))}
                </ul>
                <div className="flex flex-wrap items-end gap-2">
                  <div className="w-36">
                    <FormField id={`year-${sc.id}`} label={t.year}>
                      <Input id={`year-${sc.id}`} className={inputClass} placeholder={sc.versions[0]?.academicYear ?? "2026-27"}
                             value={years[sc.id] ?? ""} onChange={(x) => setYears({ ...years, [sc.id]: x.target.value })} />
                    </FormField>
                  </div>
                  <Button variant="outline" onClick={() => void newVersion(sc, false)}>{t.newVersion}</Button>
                  {sc.versions.length > 0 && <Button variant="outline" onClick={() => void newVersion(sc, true)}>{t.copyLatest}</Button>}
                </div>
              </li>
            ))}
          </ul>
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle><h2>{t.createTitle}</h2></CardTitle><CardDescription>{t.intro}</CardDescription></CardHeader>
        <CardContent>
          <form onSubmit={create} className="grid gap-4 sm:grid-cols-2">
            <FormField id="sc-code" label={t.fields.code} hint={t.fields.codeHint} required>
              <Input id="sc-code" required className={inputClass} value={form.code} aria-describedby="sc-code-hint"
                     onChange={(x) => setForm({ ...form, code: x.target.value.toUpperCase() })} />
            </FormField>
            <FormField id="sc-dept" label={t.fields.ownerDepartment} required>
              <Input id="sc-dept" required className={inputClass} value={form.ownerDepartment} onChange={set("ownerDepartment")} />
            </FormField>
            <FormField id="sc-name-en" label={t.fields.nameEn} required>
              <Input id="sc-name-en" required className={inputClass} value={form.nameEn} onChange={set("nameEn")} />
            </FormField>
            <FormField id="sc-name-hi" label={t.fields.nameHi} required>
              <Input id="sc-name-hi" required lang="hi" className={inputClass} value={form.nameHi} onChange={set("nameHi")} />
            </FormField>
            <FormField id="sc-desc-en" label={t.fields.descriptionEn} required>
              <textarea id="sc-desc-en" required className={textareaClass} value={form.descriptionEn} onChange={set("descriptionEn")} />
            </FormField>
            <FormField id="sc-desc-hi" label={t.fields.descriptionHi} required>
              <textarea id="sc-desc-hi" required lang="hi" className={textareaClass} value={form.descriptionHi} onChange={set("descriptionHi")} />
            </FormField>
            <FormField id="sc-category" label={t.fields.category}>
              <select id="sc-category" className={selectClass} value={form.category} onChange={set("category")}>
                <option value="SCHOLARSHIP">{s.categories.SCHOLARSHIP}</option>
                <option value="FELLOWSHIP">{s.categories.FELLOWSHIP}</option>
              </select>
            </FormField>
            <FormField id="sc-admin" label={t.fields.administeredBy}>
              <select id="sc-admin" className={selectClass} value={form.administeredBy} onChange={set("administeredBy")}>
                <option value="STATE">{s.administeredBy.STATE}</option>
                <option value="MINISTRY">{s.administeredBy.MINISTRY}</option>
              </select>
            </FormField>
            <div className="sm:col-span-2"><Button type="submit" size="lg">{t.create}</Button></div>
          </form>
        </CardContent>
      </Card>
      <p><Link href={`/${lang}/schemes`} className={buttonVariants({ variant: "ghost" })}>{s.title}</Link></p>
    </div>
  );
}

export { textareaClass };

/** Loads the version only when the disclosure is opened, so long scheme lists stay light. */
function LazyContent(props: { versionId: string; lang: Locale; t: T; nv: string }) {
  const [open, setOpen] = useState(false);
  return (
    <details className="rounded-lg border bg-muted/40" onToggle={(e) => setOpen((e.currentTarget as HTMLDetailsElement).open)}>
      <summary className="cursor-pointer px-3 py-2 text-sm font-medium text-navy">{props.t.showContent}</summary>
      {open && <div className="border-t bg-card p-3"><LatestContent {...props} /></div>}
    </details>
  );
}

/** Rule matrix + document checklist of a version (reference design p.3/6), read from the admin API. */
function LatestContent({ versionId, lang, t, nv }: { versionId: string; lang: Locale; t: T; nv: string }) {
  const [v, setV] = useState<VersionView | null>(null);
  useEffect(() => {
    let active = true;
    apiFetch<VersionView>(`/admin/scheme-versions/${versionId}`).then((x) => active && setV(x)).catch(() => undefined);
    return () => { active = false; };
  }, [versionId]);
  if (!v) return <p className="text-sm text-muted-foreground">{t.loading}</p>;
  const rules = (v.rules as RuleSet | null)?.rules ?? [];
  const docs = (v.documentRequirements as DocumentRequirement[] | null) ?? [];
  return (
    <div className="grid gap-4 lg:grid-cols-2">
      <div>
        <p className="flex items-center justify-between text-xs font-semibold tracking-wider text-muted-foreground uppercase">
          <span>{t.cardRules}</span><span className="font-mono text-info">{rules.length} {t.rulesCount}</span>
        </p>
        <ol className="mt-2 space-y-1.5">
          {rules.map((r, n) => (
            <li key={r.id} className="flex gap-2 rounded-lg border p-2.5 text-sm">
              <span aria-hidden="true" className="grid size-5 shrink-0 place-items-center rounded-full bg-navy text-[0.6875rem] font-bold text-white">{n + 1}</span>
              <span className="min-w-0 flex-1">{loc(r, "label", lang)}</span>
              {r.verification === "NEEDS_VERIFICATION" && <span className="shrink-0 rounded-full bg-warning-muted px-1.5 text-[0.6875rem] font-semibold text-warning" title={nv}><span aria-hidden="true">!</span><span className="sr-only">{nv}</span></span>}
            </li>
          ))}
        </ol>
      </div>
      <div>
        <p className="flex items-center justify-between text-xs font-semibold tracking-wider text-muted-foreground uppercase">
          <span>{t.cardDocs}</span><span className="font-mono text-info">{docs.length} {t.docsCount}</span>
        </p>
        <ul className="mt-2 space-y-1.5">
          {docs.map((d) => (
            <li key={d.code} className="flex items-center gap-2 rounded-lg border p-2.5 text-sm">
              <FileText aria-hidden="true" className="size-4 shrink-0 text-muted-foreground" />
              <span className="min-w-0 flex-1">
                <span className="block">{loc(d, "name", lang)}</span>
                <span className="block font-mono text-[0.6875rem] text-muted-foreground">{d.code} · {d.maxSizeMb} MB</span>
              </span>
            </li>
          ))}
        </ul>
      </div>
    </div>
  );
}
