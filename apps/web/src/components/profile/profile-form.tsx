"use client";

import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { GraduationCap, ShieldCheck } from "lucide-react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { InfoCard } from "@/components/portal/info-card";
import { FormField, describedBy, inputClass, selectClass } from "@/components/forms/form-field";
import { FormStatus } from "@/components/forms/form-status";
import type { Dictionary } from "@/i18n/dictionaries";
import type { Locale } from "@/i18n/config";
import { apiFetch, apiPut, ApiError } from "@/lib/api";
import { applyFieldErrors, errorMessage } from "@/lib/errors";
import { useDistricts, useInstitutions, useStates, type InstitutionRef } from "@/lib/reference";

type T = Dictionary["profile"];
type E = Dictionary["errors"];

type Profile = {
  id: string; rowVersion: number; fullName: string | null; dateOfBirth: string | null; gender: string | null; mobile: string | null;
  addressLine: string | null; pinCode: string | null; stateId: string | null; districtId: string | null; stCommunity: string | null;
  isPvtg: boolean | null; hasDisability: boolean | null; institutionId: string | null; courseLevel: string | null;
  courseName: string | null; currentYearOfStudy: number | null; lastExamPercentage: number | null;
  annualFamilyIncomeRupees: number | null; bankIfsc: string | null; bankAccountMasked: string | null;
  bankHolderIsApplicant: boolean | null; aadhaarSeededDeclared: boolean | null; completenessPercent: number; missingFields: string[];
  updatedAt: string; stateName: string | null; districtName: string | null; institutionName: string | null;
};
type History = { rowVersion: number; changedFields: string[]; changedBySelf: boolean; changedAt: string }[];

const opt = (re: RegExp, msg: string) => z.string().trim().refine((v) => v === "" || re.test(v), msg);
const schema = z.object({
  fullName: opt(/^[\p{L} .'-]{0,150}$/u, "Use letters, spaces, . ' - only."),
  dateOfBirth: z.string(),
  gender: z.string(),
  mobile: opt(/^[6-9]\d{9}$/, "Enter a 10-digit Indian mobile number."),
  addressLine: z.string().max(300),
  pinCode: opt(/^[1-9]\d{5}$/, "Enter a 6-digit PIN code."),
  stateId: z.string(),
  districtId: z.string(),
  stCommunity: z.string().max(120),
  isPvtg: z.string(),
  hasDisability: z.string(),
  instStateId: z.string(),
  instDistrictId: z.string(),
  institutionId: z.string(),
  courseLevel: z.string(),
  courseName: z.string().max(150),
  currentYearOfStudy: opt(/^[1-7]$/, "1–7"),
  lastExamPercentage: opt(/^(100(\.0{1,2})?|\d{1,2}(\.\d{1,2})?)$/, "0–100"),
  annualFamilyIncomeRupees: opt(/^\d{1,10}$/, "Whole rupees only."),
  bankIfsc: opt(/^[A-Z]{4}0[A-Z0-9]{6}$/, "Enter a valid 11-character IFSC."),
  bankAccountLast4: opt(/^\d{4}$/, "Enter only the last 4 digits."),
  bankHolderIsApplicant: z.string(),
  aadhaarSeededDeclared: z.string(),
});
type Values = z.infer<typeof schema>;
const FIELDS = Object.keys(schema.shape);

const s = (v: unknown) => (v === null || v === undefined ? "" : String(v));
const b = (v: boolean | null) => (v === null ? "" : v ? "true" : "false");
const nb = (v: string) => (v === "" ? null : v === "true");
const nn = (v: string) => (v === "" ? null : Number(v));
const ns = (v: string) => (v.trim() === "" ? null : v.trim());

function toValues(p: Profile, inst?: InstitutionRef | null): Values {
  return {
    fullName: s(p.fullName), dateOfBirth: s(p.dateOfBirth), gender: s(p.gender), mobile: s(p.mobile), addressLine: s(p.addressLine),
    pinCode: s(p.pinCode), stateId: s(p.stateId), districtId: s(p.districtId), stCommunity: s(p.stCommunity), isPvtg: b(p.isPvtg),
    hasDisability: b(p.hasDisability), instStateId: s(inst?.stateId), instDistrictId: s(inst?.districtId), institutionId: s(p.institutionId),
    courseLevel: s(p.courseLevel), courseName: s(p.courseName), currentYearOfStudy: s(p.currentYearOfStudy),
    lastExamPercentage: s(p.lastExamPercentage), annualFamilyIncomeRupees: s(p.annualFamilyIncomeRupees), bankIfsc: s(p.bankIfsc),
    bankAccountLast4: p.bankAccountMasked ? p.bankAccountMasked.slice(-4) : "", bankHolderIsApplicant: b(p.bankHolderIsApplicant),
    aadhaarSeededDeclared: b(p.aadhaarSeededDeclared),
  };
}

export function ProfileForm({ lang, t, e }: { lang: Locale; t: T; e: E }) {
  const [profile, setProfile] = useState<Profile | null>(null);
  const [history, setHistory] = useState<History>([]);
  const [status, setStatus] = useState<{ error?: string | null; success?: string | null }>({});
  const { register, handleSubmit, reset, watch, setValue, setError, formState } = useForm<Values>({ resolver: zodResolver(schema) });
  const err = formState.errors;
  const states = useStates();
  const districts = useDistricts(watch("stateId"));
  const instDistricts = useDistricts(watch("instStateId"));
  const institutions = useInstitutions(watch("instDistrictId"));

  async function load(message?: { error?: string | null; success?: string | null }) {
    const p = await apiFetch<Profile>("/me/profile");
    const inst = p.institutionId ? await apiFetch<InstitutionRef>(`/reference/institutions/${p.institutionId}`).catch(() => null) : null;
    setProfile(p);
    reset(toValues(p, inst));
    setHistory(await apiFetch<History>("/me/profile/history"));
    if (message) setStatus(message);
  }

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const p = await apiFetch<Profile>("/me/profile");
        const inst = p.institutionId ? await apiFetch<InstitutionRef>(`/reference/institutions/${p.institutionId}`).catch(() => null) : null;
        const h = await apiFetch<History>("/me/profile/history");
        if (!active) return;
        setProfile(p);
        reset(toValues(p, inst));
        setHistory(h);
      } catch (ex) {
        if (active) setStatus({ error: errorMessage(ex, e) });
      }
    })();
    return () => {
      active = false;
    };
  }, [reset, e]);

  const onSubmit = handleSubmit(async (v) => {
    if (!profile) return;
    setStatus({});
    try {
      await apiPut<Profile>("/me/profile", {
        rowVersion: profile.rowVersion, fullName: ns(v.fullName), dateOfBirth: ns(v.dateOfBirth), gender: ns(v.gender),
        mobile: ns(v.mobile), addressLine: ns(v.addressLine), pinCode: ns(v.pinCode), stateId: ns(v.stateId),
        districtId: ns(v.districtId), stCommunity: ns(v.stCommunity), isPvtg: nb(v.isPvtg), hasDisability: nb(v.hasDisability),
        institutionId: ns(v.institutionId), courseLevel: ns(v.courseLevel), courseName: ns(v.courseName),
        currentYearOfStudy: nn(v.currentYearOfStudy), lastExamPercentage: nn(v.lastExamPercentage),
        annualFamilyIncomeRupees: nn(v.annualFamilyIncomeRupees), bankIfsc: ns(v.bankIfsc), bankAccountLast4: ns(v.bankAccountLast4),
        bankHolderIsApplicant: nb(v.bankHolderIsApplicant), aadhaarSeededDeclared: nb(v.aadhaarSeededDeclared),
      });
      await load({ success: t.saved });
    } catch (ex) {
      if (ex instanceof ApiError && ex.code === "STALE_UPDATE") {
        await load({ error: t.conflict });
      } else if (applyFieldErrors(ex, setError as never, FIELDS)) {
        setStatus({ error: e.summary });
      } else {
        setStatus({ error: errorMessage(ex, e) });
      }
    }
  });

  const label = (k: keyof T["fields"]) => t.fields[k];
  const text = (name: keyof Values, labelKey: keyof T["fields"], props: Record<string, unknown> = {}, hint?: string) => (
    <FormField id={name} label={label(labelKey)} hint={hint} error={err[name]?.message}>
      <Input id={name} className={inputClass} aria-invalid={!!err[name]}
             aria-describedby={describedBy(name, hint, err[name]?.message)} {...props} {...register(name)} />
    </FormField>
  );
  const select = (name: keyof Values, labelKey: keyof T["fields"], options: { value: string; label: string }[], hint?: string,
                  onChange?: () => void) => (
    <FormField id={name} label={label(labelKey)} hint={hint} error={err[name]?.message}>
      <select id={name} className={selectClass} aria-invalid={!!err[name]} aria-describedby={describedBy(name, hint, err[name]?.message)}
              {...register(name, { onChange })}>
        <option value="">{t.select}</option>
        {options.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
      </select>
    </FormField>
  );
  const yesNo = [{ value: "true", label: t.yes }, { value: "false", label: t.no }];
  const missingLabels = (profile?.missingFields ?? []).map((f) => t.fields[f as keyof T["fields"]] ?? f);
  const fmt = (iso: string) => new Intl.DateTimeFormat(lang === "hi" ? "hi-IN" : "en-IN", { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));

  if (!profile) {
    return <div aria-live="polite"><FormStatus error={status.error} /></div>;
  }

  const sm = t.summary;
  const yn = (v: boolean | null) => (v === null ? null : v ? t.yes : t.no);
  const rupees = (n: number | null) => (n === null ? null : `₹${new Intl.NumberFormat("en-IN").format(n)}`);
  const level = profile.courseLevel ? t.options.courseLevel[profile.courseLevel as keyof T["options"]["courseLevel"]] ?? profile.courseLevel : null;

  return (
    <div className="space-y-6">
    <div className="grid gap-4 md:grid-cols-2">
      <InfoCard title={sm.identityTitle} empty={sm.notProvided} icon={<ShieldCheck aria-hidden="true" className="size-4" />} rows={[
        { label: t.fields.stCommunity, value: profile.stCommunity },
        { label: sm.pvtg, value: yn(profile.isPvtg) },
        { label: sm.disability, value: yn(profile.hasDisability) },
        { label: t.fields.stateId, value: [profile.districtName, profile.stateName].filter(Boolean).join(", ") },
      ]} />
      <InfoCard title={sm.academicTitle} empty={sm.notProvided} icon={<GraduationCap aria-hidden="true" className="size-4" />} rows={[
        { label: t.fields.institutionId, value: profile.institutionName },
        { label: sm.course, value: [level, profile.courseName, profile.currentYearOfStudy ? `${sm.year} ${profile.currentYearOfStudy}` : null].filter(Boolean).join(" · ") },
        { label: sm.income, value: rupees(profile.annualFamilyIncomeRupees) },
        { label: sm.bankAccount, value: profile.bankIfsc ? `${profile.bankIfsc} · ${profile.bankAccountMasked ?? ""}` : null, mono: true },
        { label: sm.aadhaarSeeded, value: yn(profile.aadhaarSeededDeclared) },
      ]} footer={sm.declaredOnly} />
    </div>
    <div className="grid gap-6 lg:grid-cols-[1fr_18rem]">
      <form onSubmit={onSubmit} noValidate className="space-y-6">
        <FormStatus error={status.error} success={status.success} />
        <Card>
          <CardHeader><CardTitle>{t.sections.personal}</CardTitle></CardHeader>
          <CardContent className="grid gap-4 sm:grid-cols-2">
            {text("fullName", "fullName", { autoComplete: "name" })}
            {text("dateOfBirth", "dateOfBirth", { type: "date", autoComplete: "bday" })}
            {select("gender", "gender", Object.entries(t.options.gender).map(([value, l]) => ({ value, label: l })))}
            {text("mobile", "mobile", { inputMode: "numeric", autoComplete: "tel-national", maxLength: 10 }, t.hints.mobile)}
          </CardContent>
        </Card>
        <Card>
          <CardHeader><CardTitle>{t.sections.address}</CardTitle></CardHeader>
          <CardContent className="grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">{text("addressLine", "addressLine", { autoComplete: "street-address" })}</div>
            {select("stateId", "stateId", states.map((x) => ({ value: x.id, label: x.name })), undefined, () => setValue("districtId", ""))}
            {select("districtId", "districtId", districts.map((x) => ({ value: x.id, label: x.name })))}
            {text("pinCode", "pinCode", { inputMode: "numeric", autoComplete: "postal-code", maxLength: 6 })}
          </CardContent>
        </Card>
        <Card>
          <CardHeader><CardTitle>{t.sections.community}</CardTitle></CardHeader>
          <CardContent className="grid gap-4 sm:grid-cols-2">
            {text("stCommunity", "stCommunity")}
            {select("isPvtg", "isPvtg", yesNo)}
            {select("hasDisability", "hasDisability", yesNo)}
          </CardContent>
        </Card>
        <Card>
          <CardHeader><CardTitle>{t.sections.academic}</CardTitle></CardHeader>
          <CardContent className="grid gap-4 sm:grid-cols-2">
            {select("instStateId", "institutionState", states.map((x) => ({ value: x.id, label: x.name })), t.hints.institutionId,
                    () => { setValue("instDistrictId", ""); setValue("institutionId", ""); })}
            {select("instDistrictId", "institutionDistrict", instDistricts.map((x) => ({ value: x.id, label: x.name })), undefined,
                    () => setValue("institutionId", ""))}
            <div className="sm:col-span-2">
              {select("institutionId", "institutionId", institutions.map((x) => ({ value: x.id, label: x.name })))}
            </div>
            {select("courseLevel", "courseLevel", Object.entries(t.options.courseLevel).map(([value, l]) => ({ value, label: l })))}
            {text("courseName", "courseName")}
            {text("currentYearOfStudy", "currentYearOfStudy", { inputMode: "numeric", maxLength: 1 })}
            {text("lastExamPercentage", "lastExamPercentage", { inputMode: "decimal" })}
          </CardContent>
        </Card>
        <Card>
          <CardHeader><CardTitle>{t.sections.financial}</CardTitle></CardHeader>
          <CardContent className="grid gap-4 sm:grid-cols-2">
            {text("annualFamilyIncomeRupees", "annualFamilyIncomeRupees", { inputMode: "numeric" }, t.hints.incomeHint)}
          </CardContent>
        </Card>
        <Card>
          <CardHeader><CardTitle>{t.sections.bank}</CardTitle></CardHeader>
          <CardContent className="grid gap-4 sm:grid-cols-2">
            {text("bankIfsc", "bankIfsc", { autoCapitalize: "characters", maxLength: 11 })}
            {text("bankAccountLast4", "bankAccountLast4", { inputMode: "numeric", maxLength: 4 }, t.hints.bankAccountLast4)}
            {select("bankHolderIsApplicant", "bankHolderIsApplicant", yesNo)}
          </CardContent>
        </Card>
        <Card>
          <CardHeader><CardTitle>{t.sections.declarations}</CardTitle></CardHeader>
          <CardContent>{select("aadhaarSeededDeclared", "aadhaarSeededDeclared", yesNo, t.hints.aadhaarSeededDeclared)}</CardContent>
        </Card>
        <Button type="submit" size="lg" disabled={formState.isSubmitting}>{formState.isSubmitting ? t.saving : t.save}</Button>
      </form>

      <aside className="space-y-4 lg:sticky lg:top-4 lg:self-start">
        <Card>
          <CardHeader><CardTitle>{t.completeness}</CardTitle></CardHeader>
          <CardContent className="space-y-3">
            <div role="meter" aria-valuemin={0} aria-valuemax={100} aria-valuenow={profile.completenessPercent}
                 aria-label={t.completeness} className="h-2.5 w-full overflow-hidden rounded-full bg-muted">
              <div className="h-full rounded-full bg-primary" style={{ width: `${profile.completenessPercent}%` }} />
            </div>
            <p className="text-2xl font-semibold tabular-nums">{profile.completenessPercent}%</p>
            {missingLabels.length === 0 ? (
              <p className="text-sm text-success">{t.complete}</p>
            ) : (
              <div className="text-sm">
                <p className="font-medium">{t.missing}</p>
                <ul className="mt-1 list-disc space-y-0.5 pl-5 text-muted-foreground">
                  {missingLabels.map((m) => <li key={m}>{m}</li>)}
                </ul>
              </div>
            )}
            <p className="text-xs text-muted-foreground">{t.lastSaved}: {fmt(profile.updatedAt)}</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader><CardTitle>{t.historyTitle}</CardTitle></CardHeader>
          <CardContent>
            {history.length === 0 ? (
              <p className="text-sm text-muted-foreground">{t.historyEmpty}</p>
            ) : (
              <ol className="space-y-2 text-sm">
                {history.slice(0, 8).map((h) => (
                  <li key={h.rowVersion}>
                    <span className="font-medium">{fmt(h.changedAt)}</span> · {h.changedFields.length} {t.historyFields}{" "}
                    {h.changedBySelf ? t.historyBySelf : t.historyByOther}
                  </li>
                ))}
              </ol>
            )}
          </CardContent>
        </Card>
      </aside>
    </div>
    </div>
  );
}
