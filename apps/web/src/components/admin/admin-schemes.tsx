"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { Button, buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { FormField, inputClass, selectClass } from "@/components/forms/form-field";
import { FormStatus } from "@/components/forms/form-status";
import { StatusChip } from "@/components/system/status-chip";
import { DemoTag } from "@/components/schemes/scheme-badges";
import type { Locale } from "@/i18n/config";
import type { Dictionary } from "@/i18n/dictionaries";
import { apiFetch, apiPost } from "@/lib/api";
import { errorMessage } from "@/lib/errors";
import { locCamel, type SchemeSummary, type VersionView } from "@/lib/schemes";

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
          <ul className="divide-y">
            {schemes?.map((sc) => (
              <li key={sc.id} data-scheme={sc.code} className="space-y-3 py-4">
                <div className="flex flex-wrap items-center gap-2">
                  <h3 className="font-medium">{locCamel(sc, "name", lang)}</h3>
                  <span className="font-mono text-xs text-muted-foreground">{sc.code}</span>
                  {sc.demo && <DemoTag label={s.demo} />}
                </div>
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
