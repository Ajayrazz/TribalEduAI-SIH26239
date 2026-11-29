"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { ArrowLeft } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { FormField, inputClass } from "@/components/forms/form-field";
import { FormStatus } from "@/components/forms/form-status";
import { StatusChip } from "@/components/system/status-chip";
import { DemoTag } from "@/components/schemes/scheme-badges";
import { textareaClass } from "@/components/admin/admin-schemes";
import type { Locale } from "@/i18n/config";
import type { Dictionary } from "@/i18n/dictionaries";
import { ApiError, apiFetch, apiPost, apiPut } from "@/lib/api";
import { errorMessage } from "@/lib/errors";
import { locCamel, type Issue, type VersionView } from "@/lib/schemes";
import { useSession } from "@/lib/session";

type T = Dictionary["schemeAdmin"];
const SECTIONS = ["config", "formSchema", "documentRequirements", "workflowStages", "rules"] as const;
type Section = (typeof SECTIONS)[number];

const pretty = (v: unknown) => JSON.stringify(v, null, 2);

/**
 * Version editor and review screen. Content is edited as validated JSON sections (structured editors are a later
 * enhancement); every change is checked on the server, which remains the authority for status and dual approval.
 */
export function SchemeVersionEditor({ lang, id, t, s, e }: { lang: Locale; id: string; t: T; s: Dictionary["schemes"]; e: Dictionary["errors"] }) {
  const { me } = useSession();
  const te = t.editor;
  const [v, setV] = useState<VersionView | null>(null);
  const [meta, setMeta] = useState({ opensOn: "", closesOn: "", sourceRef: "", sourceUri: "", sourceChecksum: "" });
  const [json, setJson] = useState<Record<Section, string>>({ config: "", formSchema: "", documentRequirements: "", workflowStages: "", rules: "" });
  const [issues, setIssues] = useState<Issue[] | null>(null);
  const [notes, setNotes] = useState("");
  const [ack, setAck] = useState(false);
  const [status, setStatus] = useState<{ error?: string | null; success?: string | null }>({});

  const show = useCallback((x: VersionView) => {
    setV(x);
    setMeta({ opensOn: x.opensOn ?? "", closesOn: x.closesOn ?? "", sourceRef: x.sourceRef ?? "", sourceUri: x.sourceUri ?? "", sourceChecksum: x.sourceChecksum ?? "" });
    setJson({ config: pretty(x.config), formSchema: pretty(x.formSchema), documentRequirements: pretty(x.documentRequirements),
      workflowStages: pretty(x.workflowStages), rules: pretty(x.rules) });
  }, []);

  useEffect(() => {
    let active = true;
    apiFetch<VersionView>(`/admin/scheme-versions/${id}`)
      .then((x) => active && show(x))
      .catch((ex) => active && setStatus({ error: errorMessage(ex, e) }));
    return () => { active = false; };
  }, [id, e, show]);

  function fail(ex: unknown) {
    if (ex instanceof ApiError && ex.code === "SCHEME_CONTENT_INVALID") {
      setIssues(ex.fieldErrors.map((f) => ({ path: f.field, message: f.message })));
    }
    setStatus({ error: errorMessage(ex, e) });
  }

  async function run(fn: () => Promise<VersionView>, success: string) {
    setStatus({});
    try {
      show(await fn());
      setStatus({ success });
      setNotes("");
      setAck(false);
    } catch (ex) {
      fail(ex);
    }
  }

  async function save(): Promise<VersionView> {
    const body: Record<string, unknown> = { rowVersion: v!.rowVersion };
    for (const [k, val] of Object.entries(meta)) body[k] = val.trim() === "" ? null : val.trim();
    const bad: Issue[] = [];
    for (const sec of SECTIONS) {
      try {
        body[sec] = JSON.parse(json[sec]);
      } catch {
        bad.push({ path: sec, message: `${te[sec]} ${te.invalidJson}` });
      }
    }
    if (bad.length) {
      setIssues(bad);
      throw new ApiError(400, "SCHEME_CONTENT_INVALID", "invalid json", undefined, bad.map((b) => ({ field: b.path, code: "JSON", message: b.message })));
    }
    setIssues(null);
    return apiPut<VersionView>(`/admin/scheme-versions/${id}`, body);
  }

  async function validate() {
    setStatus({});
    try {
      const r = await apiPost<{ valid: boolean; issues: Issue[] }>(`/admin/scheme-versions/${id}/validate`);
      setIssues(r.issues);
      if (r.valid) setStatus({ success: te.ready });
    } catch (ex) {
      fail(ex);
    }
  }

  if (!v) return <div className="space-y-4"><FormStatus error={status.error} />{!status.error && <p className="text-muted-foreground">{t.loading}</p>}</div>;

  const draft = v.status === "DRAFT";
  const own = !!me && [v.createdByEmail, v.submittedByEmail].includes(me.email.toLowerCase());
  const unverified = v.unverifiedRules + v.unverifiedParams;

  return (
    <div className="space-y-6">
      <Link href={`/${lang}/admin/schemes`} className="inline-flex items-center gap-1 text-sm font-medium text-primary underline-offset-4 hover:underline">
        <ArrowLeft aria-hidden="true" className="size-4" />{te.back}
      </Link>
      <header className="space-y-2">
        <div className="flex flex-wrap items-center gap-2">
          <StatusChip status={v.status} label={t.statuses[v.status]} />
          <span className="font-mono text-sm text-muted-foreground">{v.schemeCode}</span>
          {v.demo && <DemoTag label={s.demo} />}
        </div>
        <h2 className="text-xl font-semibold">{locCamel(v, "schemeName", lang)} · {v.academicYear} · {te.title} {v.versionNo}</h2>
      </header>
      <FormStatus error={status.error} success={status.success} />
      {!draft && <p className="rounded-lg bg-muted p-3 text-sm">{te.readOnly}</p>}

      {issues && issues.length > 0 && (
        <section aria-labelledby="issues" className="rounded-xl border border-destructive/40 bg-destructive-muted p-4">
          <h3 id="issues" className="font-semibold text-destructive">{te.issues} ({issues.length})</h3>
          <ul className="mt-2 list-disc space-y-1 pl-5 text-sm">
            {issues.map((i, n) => <li key={n}><code className="font-mono text-xs">{i.path}</code>: {i.message}</li>)}
          </ul>
        </section>
      )}

      <Card>
        <CardHeader><CardTitle><h3>{te.metadata}</h3></CardTitle></CardHeader>
        <CardContent className="grid gap-4 sm:grid-cols-2">
          <FormField id="v-opens" label={te.opensOn}>
            <Input id="v-opens" type="date" disabled={!draft} className={inputClass} value={meta.opensOn} onChange={(x) => setMeta({ ...meta, opensOn: x.target.value })} />
          </FormField>
          <FormField id="v-closes" label={te.closesOn}>
            <Input id="v-closes" type="date" disabled={!draft} className={inputClass} value={meta.closesOn} onChange={(x) => setMeta({ ...meta, closesOn: x.target.value })} />
          </FormField>
          <FormField id="v-ref" label={te.sourceRef}>
            <Input id="v-ref" disabled={!draft} className={inputClass} value={meta.sourceRef} onChange={(x) => setMeta({ ...meta, sourceRef: x.target.value })} />
          </FormField>
          <FormField id="v-uri" label={te.sourceUri}>
            <Input id="v-uri" type="url" disabled={!draft} className={inputClass} value={meta.sourceUri} onChange={(x) => setMeta({ ...meta, sourceUri: x.target.value })} />
          </FormField>
          <div className="sm:col-span-2">
            <FormField id="v-sum" label={te.sourceChecksum}>
              <Input id="v-sum" disabled={!draft} className={`${inputClass} font-mono`} value={meta.sourceChecksum} onChange={(x) => setMeta({ ...meta, sourceChecksum: x.target.value })} />
            </FormField>
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle><h3>{te.sections}</h3></CardTitle><CardDescription>{te.sectionsHint}</CardDescription></CardHeader>
        <CardContent className="space-y-4">
          {SECTIONS.map((sec) => (
            <FormField key={sec} id={`v-${sec}`} label={te[sec]}>
              <textarea id={`v-${sec}`} readOnly={!draft} spellCheck={false} className={`${textareaClass} min-h-48 font-mono text-sm`}
                        value={json[sec]} onChange={(x) => setJson({ ...json, [sec]: x.target.value })} />
            </FormField>
          ))}
          <div className="flex flex-wrap gap-2">
            {draft && <Button size="lg" onClick={() => void run(save, te.saved)}>{te.save}</Button>}
            <Button size="lg" variant="outline" onClick={() => void validate()}>{te.validate}</Button>
            {draft && (
              <Button size="lg" variant="outline"
                      onClick={() => void run(async () => { await save(); return apiPost<VersionView>(`/admin/scheme-versions/${id}/submit`); }, te.submitted)}>
                {te.submit}
              </Button>
            )}
          </div>
        </CardContent>
      </Card>

      {v.status === "IN_REVIEW" && (
        <Card>
          <CardHeader><CardTitle><h3>{te.reviewTitle}</h3></CardTitle><CardDescription>{t.dualApproval}</CardDescription></CardHeader>
          <CardContent className="space-y-4">
            {own && <p className="rounded-lg bg-warning-muted p-3 text-sm text-warning">{te.ownVersion}</p>}
            <p className="text-sm">{te.unverified}: <span className="font-semibold">{unverified}</span></p>
            <FormField id="v-notes" label={te.reviewNotes}>
              <textarea id="v-notes" className={textareaClass} value={notes} onChange={(x) => setNotes(x.target.value)} />
            </FormField>
            {unverified > 0 && (
              <label className="flex items-start gap-2 text-sm">
                <input type="checkbox" className="mt-1 size-4" checked={ack} onChange={(x) => setAck(x.target.checked)} />
                <span>{te.acknowledge}</span>
              </label>
            )}
            <div className="flex flex-wrap gap-2">
              <Button size="lg" onClick={() => void run(() => apiPost<VersionView>(`/admin/scheme-versions/${id}/approve`,
                { notes: notes || null, acknowledgeUnverifiedRules: ack }), te.approved)}>{te.approve}</Button>
              <Button size="lg" variant="outline" onClick={() => void run(() => apiPost<VersionView>(`/admin/scheme-versions/${id}/return`,
                { notes }), te.returned)}>{te.return}</Button>
            </div>
          </CardContent>
        </Card>
      )}

      {v.status === "PUBLISHED" && (
        <Button variant="destructive" onClick={() => {
          if (window.confirm(te.retireConfirm)) void run(() => apiPost<VersionView>(`/admin/scheme-versions/${id}/retire`, { notes: null }), te.retired);
        }}>{te.retire}</Button>
      )}

      <div className="grid gap-4 sm:grid-cols-2">
        <Card>
          <CardHeader><CardTitle><h3>{te.trail}</h3></CardTitle></CardHeader>
          <CardContent>
            <ol className="space-y-2 text-sm">
              {v.reviews.map((r, n) => (
                <li key={n}>
                  <span className="font-medium">{te.actions[r.action as keyof T["editor"]["actions"]] ?? r.action}</span>
                  {" · "}<span className="break-all">{r.actorEmail ?? "—"}</span>
                  {" · "}<time dateTime={r.actedAt}>{new Date(r.actedAt).toLocaleString(lang === "hi" ? "hi-IN" : "en-IN")}</time>
                  {r.notes && <p className="text-muted-foreground">{r.notes}</p>}
                </li>
              ))}
            </ol>
          </CardContent>
        </Card>
        <Card>
          <CardHeader><CardTitle><h3>{te.hashes}</h3></CardTitle></CardHeader>
          <CardContent>
            <dl className="space-y-1 text-sm">
              <dt className="text-muted-foreground">{te.createdBy}</dt><dd className="break-all">{v.createdByEmail ?? "—"}</dd>
              <dt className="text-muted-foreground">{te.submittedBy}</dt><dd className="break-all">{v.submittedByEmail ?? "—"}</dd>
              <dt className="text-muted-foreground">{te.approvedBy}</dt><dd className="break-all">{v.approvedByEmail ?? "—"}</dd>
              <dt className="text-muted-foreground">{te.rulesHash}</dt><dd className="font-mono text-xs break-all">{v.rulesHash ?? "—"}</dd>
              <dt className="text-muted-foreground">{te.contentHash}</dt><dd className="font-mono text-xs break-all">{v.contentHash ?? "—"}</dd>
            </dl>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
