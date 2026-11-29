"use client";

import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from "react";
import { apiFetch, apiPost, ApiError } from "@/lib/api";

export type Role =
  | "APPLICANT" | "INSTITUTION_VERIFIER" | "DISTRICT_OFFICER" | "STATE_OFFICER" | "MINISTRY_SCRUTINY_OFFICER"
  | "SELECTION_COMMITTEE_MEMBER" | "APPROVING_AUTHORITY" | "SCHEME_ADMIN" | "FELLOWSHIP_ADMIN" | "GRIEVANCE_OFFICER"
  | "AUDITOR" | "SYSTEM_ADMIN";
export type ScopeType = "GLOBAL" | "STATE" | "DISTRICT" | "INSTITUTION" | "SCHEME";
export type Grant = { grantId: string; role: Role; scopeType: ScopeType; scopeId: string | null; scopeName: string | null };
export type Me = { id: string; email: string; status: string; preferredLocale: "en" | "hi"; demo: boolean; roles: Grant[] };

type SessionState = {
  me: Me | null;
  loading: boolean;
  refresh: () => Promise<Me | null>;
  signOut: () => Promise<void>;
  setMe: (me: Me | null) => void;
  hasRole: (role: Role) => boolean;
};

const SessionContext = createContext<SessionState | null>(null);

/** Client-side view of the server session. Authorisation is always enforced by the API; this only drives the UI. */
export function SessionProvider({ children }: { children: ReactNode }) {
  const [me, setMe] = useState<Me | null>(null);
  const [loading, setLoading] = useState(true);

  const refresh = useCallback(async () => {
    try {
      const m = await apiFetch<Me>("/me");
      setMe(m);
      return m;
    } catch (e) {
      if (!(e instanceof ApiError) || e.status !== 401) console.warn("session check failed");
      setMe(null);
      return null;
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    apiFetch<Me>("/me")
      .then((m) => active && setMe(m))
      .catch(() => active && setMe(null))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, []);

  const signOut = useCallback(async () => {
    try {
      await apiPost("/auth/logout");
    } finally {
      setMe(null);
    }
  }, []);

  const hasRole = useCallback((role: Role) => !!me?.roles.some((g) => g.role === role), [me]);

  return (
    <SessionContext.Provider value={{ me, loading, refresh, signOut, setMe, hasRole }}>{children}</SessionContext.Provider>
  );
}

export function useSession(): SessionState {
  const ctx = useContext(SessionContext);
  if (!ctx) throw new Error("useSession must be used inside SessionProvider");
  return ctx;
}
