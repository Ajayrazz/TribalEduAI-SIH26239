"use client";

import { useEffect, useState } from "react";
import { apiFetch } from "@/lib/api";

export type StateRef = { id: string; code: string; name: string; demo: boolean };
export type DistrictRef = { id: string; stateId: string; code: string; name: string; demo: boolean };
export type InstitutionRef = {
  id: string; code: string; name: string; category: string; districtId: string; stateId: string; empanelled: boolean; demo: boolean;
};

/** Loads a list for a key (e.g. a parent id); returns [] while loading or when the key is empty. No synchronous setState in effects. */
function useKeyedList<T>(key: string | null | undefined, path: (k: string) => string): T[] {
  const [data, setData] = useState<{ key: string; items: T[] } | null>(null);
  useEffect(() => {
    if (!key) return;
    let active = true;
    apiFetch<T[]>(path(key))
      .then((items) => active && setData({ key, items }))
      .catch(() => active && setData({ key, items: [] }));
    return () => {
      active = false;
    };
    // path is a stable inline function per call site
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key]);
  return data && data.key === key ? data.items : [];
}

export const useStates = () => useKeyedList<StateRef>("all", () => "/reference/states");
export const useDistricts = (stateId?: string | null) => useKeyedList<DistrictRef>(stateId, (k) => `/reference/states/${k}/districts`);
export const useInstitutions = (districtId?: string | null) =>
  useKeyedList<InstitutionRef>(districtId, (k) => `/reference/districts/${k}/institutions`);
