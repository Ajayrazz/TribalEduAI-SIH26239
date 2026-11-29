"use client";

import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { FormField, inputClass, selectClass } from "@/components/forms/form-field";
import { FormStatus } from "@/components/forms/form-status";
import { StatusChip } from "@/components/system/status-chip";
import type { Dictionary } from "@/i18n/dictionaries";
import { apiDelete, apiFetch, apiPost } from "@/lib/api";
import { errorMessage } from "@/lib/errors";
import { useDistricts, useInstitutions, useStates } from "@/lib/reference";
import type { Grant, Role, ScopeType } from "@/lib/session";

type T = Dictionary["admin"];
type E = Dictionary["errors"];
type UserSummary = { id: string; email: string; status: string; demo: boolean; createdAt: string; locked: boolean; roles: Grant[] };

/** Mirrors the server's roles.scope_types (the server remains the authority). SCHEME scope arrives with schemes (Phase 3). */
const ROLE_SCOPES: Partial<Record<Role, ScopeType[]>> = {
  INSTITUTION_VERIFIER: ["INSTITUTION"], DISTRICT_OFFICER: ["DISTRICT"], STATE_OFFICER: ["STATE"],
  MINISTRY_SCRUTINY_OFFICER: ["GLOBAL"], SELECTION_COMMITTEE_MEMBER: ["GLOBAL"], APPROVING_AUTHORITY: ["GLOBAL"],
  SCHEME_ADMIN: ["GLOBAL"], FELLOWSHIP_ADMIN: ["GLOBAL"], GRIEVANCE_OFFICER: ["GLOBAL", "STATE"], AUDITOR: ["GLOBAL"], SYSTEM_ADMIN: ["GLOBAL"],
};
const STATUS_CHIP: Record<string, string> = { ACTIVE: "UP", PENDING_VERIFICATION: "PENDING", DISABLED: "DOWN" };

export function AdminUsers({ t, e }: { t: T; e: E }) {
  const [query, setQuery] = useState("");
  const [users, setUsers] = useState<UserSummary[] | null>(null);
  const [status, setStatus] = useState<{ error?: string | null; success?: string | null }>({});
  const [email, setEmail] = useState("");
  const [role, setRole] = useState<Role>("INSTITUTION_VERIFIER");
  const scopes = ROLE_SCOPES[role] ?? ["GLOBAL"];
  const [scopeType, setScopeType] = useState<ScopeType>(scopes[0]);
  const [stateId, setStateId] = useState("");
  const [districtId, setDistrictId] = useState("");
  const [institutionId, setInstitutionId] = useState("");
  const states = useStates();
  const districts = useDistricts(stateId);
  const institutions = useInstitutions(districtId);

  const search = async (q: string) => {
    try {
      setUsers(await apiFetch<UserSummary[]>(`/admin/users?q=${encodeURIComponent(q)}`));
    } catch (ex) {
      setStatus({ error: errorMessage(ex, e) });
    }
  };

  useEffect(() => {
    let active = true;
    apiFetch<UserSummary[]>("/admin/users?q=")
      .then((u) => active && setUsers(u))
      .catch((ex) => active && setStatus({ error: errorMessage(ex, e) }));
    return () => {
      active = false;
    };
  }, [e]);

  const scopeId = scopeType === "STATE" ? stateId : scopeType === "DISTRICT" ? districtId : scopeType === "INSTITUTION" ? institutionId : "";

  async function create(ev: React.FormEvent) {
    ev.preventDefault();
    setStatus({});
    try {
      await apiPost("/admin/users", { email, roles: [{ role, scopeType, scopeId: scopeId || null }] });
      setStatus({ success: t.created });
      setEmail("");
      await search(query);
    } catch (ex) {
      setStatus({ error: errorMessage(ex, e) });
    }
  }

  async function act(fn: () => Promise<unknown>) {
    setStatus({});
    try {
      await fn();
      await search(query);
    } catch (ex) {
      setStatus({ error: errorMessage(ex, e) });
    }
  }

  return (
    <div className="space-y-6">
      <FormStatus error={status.error} success={status.success} />
      <Card>
        <CardHeader>
          <CardTitle>{t.createTitle}</CardTitle>
          <CardDescription>{t.sodNote}</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={create} className="grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <FormField id="new-email" label={t.email} required>
                <Input id="new-email" type="email" required className={inputClass} value={email} onChange={(x) => setEmail(x.target.value)} />
              </FormField>
            </div>
            <FormField id="new-role" label={t.role}>
              <select id="new-role" className={selectClass} value={role}
                      onChange={(x) => { const r = x.target.value as Role; setRole(r); setScopeType((ROLE_SCOPES[r] ?? ["GLOBAL"])[0]); }}>
                {(Object.keys(ROLE_SCOPES) as Role[]).map((r) => <option key={r} value={r}>{t.roles[r]}</option>)}
              </select>
            </FormField>
            <FormField id="new-scope" label={t.scopeType}>
              <select id="new-scope" className={selectClass} value={scopeType} onChange={(x) => setScopeType(x.target.value as ScopeType)}>
                {scopes.map((sc) => <option key={sc} value={sc}>{t.scopes[sc]}</option>)}
              </select>
            </FormField>
            {scopeType !== "GLOBAL" && (
              <FormField id="scope-state" label={t.scopeState} required>
                <select id="scope-state" className={selectClass} value={stateId}
                        onChange={(x) => { setStateId(x.target.value); setDistrictId(""); setInstitutionId(""); }}>
                  <option value="">—</option>
                  {states.map((x) => <option key={x.id} value={x.id}>{x.name}</option>)}
                </select>
              </FormField>
            )}
            {(scopeType === "DISTRICT" || scopeType === "INSTITUTION") && (
              <FormField id="scope-district" label={t.scopeDistrict} required>
                <select id="scope-district" className={selectClass} value={districtId}
                        onChange={(x) => { setDistrictId(x.target.value); setInstitutionId(""); }}>
                  <option value="">—</option>
                  {districts.map((x) => <option key={x.id} value={x.id}>{x.name}</option>)}
                </select>
              </FormField>
            )}
            {scopeType === "INSTITUTION" && (
              <div className="sm:col-span-2">
                <FormField id="scope-institution" label={t.scopeInstitution} required>
                  <select id="scope-institution" className={selectClass} value={institutionId} onChange={(x) => setInstitutionId(x.target.value)}>
                    <option value="">—</option>
                    {institutions.map((x) => <option key={x.id} value={x.id}>{x.name}</option>)}
                  </select>
                </FormField>
              </div>
            )}
            <div className="sm:col-span-2">
              <Button type="submit" size="lg">{t.create}</Button>
            </div>
          </form>
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle>{t.title}</CardTitle></CardHeader>
        <CardContent className="space-y-4">
          <form className="flex flex-wrap items-end gap-2" onSubmit={(ev) => { ev.preventDefault(); void search(query); }}>
            <div className="min-w-60 flex-1">
              <FormField id="user-search" label={t.search}>
                <Input id="user-search" type="search" className={inputClass} value={query} onChange={(x) => setQuery(x.target.value)} />
              </FormField>
            </div>
            <Button type="submit" variant="outline" size="lg">{t.searchButton}</Button>
          </form>
          {users && users.length === 0 && <p className="text-muted-foreground">{t.empty}</p>}
          <ul className="divide-y" aria-live="polite">
            {users?.map((u) => (
              <li key={u.id} className="flex flex-col gap-2 py-3 sm:flex-row sm:items-start sm:justify-between">
                <div className="space-y-1">
                  <p className="font-medium break-all">{u.email}</p>
                  <div className="flex flex-wrap items-center gap-2 text-sm">
                    <StatusChip status={STATUS_CHIP[u.status] ?? "PENDING"} label={t.statuses[u.status as keyof T["statuses"]] ?? u.status} />
                    {u.locked && <span className="text-warning">{t.locked}</span>}
                    {u.demo && <span className="rounded bg-notice px-1.5 text-xs text-notice-foreground">DEMO</span>}
                  </div>
                  <ul className="flex flex-wrap gap-1.5 text-sm">
                    {u.roles.map((g) => (
                      <li key={g.grantId} className="flex items-center gap-1 rounded-md border px-2 py-0.5">
                        <span>{t.roles[g.role]}{g.scopeName ? ` · ${g.scopeName}` : ""}</span>
                        {g.role !== "APPLICANT" && (
                          <button type="button" className="rounded px-1 text-destructive hover:bg-destructive-muted"
                                  aria-label={`${t.revoke}: ${t.roles[g.role]}`}
                                  onClick={() => void act(() => apiDelete(`/admin/users/${u.id}/roles/${g.grantId}`))}>×</button>
                        )}
                      </li>
                    ))}
                  </ul>
                </div>
                <div>
                  {u.status === "DISABLED" ? (
                    <Button variant="outline" onClick={() => void act(() => apiPost(`/admin/users/${u.id}/enable`))}>{t.enable}</Button>
                  ) : (
                    <Button variant="destructive"
                            onClick={() => { if (window.confirm(t.confirmDisable)) void act(() => apiPost(`/admin/users/${u.id}/disable`)); }}>
                      {t.disable}
                    </Button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        </CardContent>
      </Card>
    </div>
  );
}
