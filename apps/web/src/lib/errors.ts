import { ApiError } from "@/lib/api";

export type ErrorDict = { generic: string; network: string; codes: Record<string, string> };

/** Localised message for an API error code; falls back to a generic message (server text is English-only). */
export function errorMessage(e: unknown, t: ErrorDict): string {
  if (e instanceof ApiError) return t.codes[e.code] ?? t.generic;
  return t.network;
}

/** Applies server field errors to a react-hook-form instance; returns true if any were applied. */
export function applyFieldErrors(
  e: unknown,
  setError: (name: never, error: { type: string; message: string }) => void,
  known: readonly string[],
): boolean {
  if (!(e instanceof ApiError) || e.fieldErrors.length === 0) return false;
  let applied = false;
  for (const fe of e.fieldErrors) {
    if (known.includes(fe.field)) {
      setError(fe.field as never, { type: "server", message: fe.message });
      applied = true;
    }
  }
  return applied;
}
