/**
 * Browser client for the TribalEduAI API. All calls go to the same origin (/api/*), proxied by Next.js,
 * so session cookies stay first-party and no API URL or secret is exposed to the client.
 */

export type ApiEnvelope<T> = { data: T; meta: { traceId: string } };
export type ApiErrorBody = {
  error: { code: string; message: string; fieldErrors: { field: string; code: string; message: string }[]; traceId: string };
};

export class ApiError extends Error {
  constructor(
    public readonly status: number,
    public readonly code: string,
    message: string,
    public readonly traceId?: string,
  ) {
    super(message);
  }
}

const CSRF_COOKIE = "XSRF-TOKEN";
const CSRF_HEADER = "X-XSRF-TOKEN";

/** Reads Spring Security's SPA CSRF cookie. */
export function readCsrfToken(cookieString: string = typeof document === "undefined" ? "" : document.cookie): string | null {
  const match = cookieString.split("; ").find((c) => c.startsWith(`${CSRF_COOKIE}=`));
  return match ? decodeURIComponent(match.slice(CSRF_COOKIE.length + 1)) : null;
}

async function ensureCsrfToken(): Promise<string | null> {
  let token = readCsrfToken();
  if (!token) {
    // Any GET makes the API issue the XSRF-TOKEN cookie.
    await fetch("/api/v1/system/status", { credentials: "same-origin" });
    token = readCsrfToken();
  }
  return token;
}

export async function apiFetch<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? "GET").toUpperCase();
  const headers = new Headers(init.headers);
  headers.set("Accept", "application/json");
  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const token = await ensureCsrfToken();
    if (token) headers.set(CSRF_HEADER, token);
  }
  const res = await fetch(`/api/v1${path}`, { ...init, method, headers, credentials: "same-origin" });
  const body = await res.json().catch(() => null);
  if (!res.ok) {
    const err = (body as ApiErrorBody | null)?.error;
    throw new ApiError(res.status, err?.code ?? `HTTP_${res.status}`, err?.message ?? res.statusText, err?.traceId);
  }
  return (body as ApiEnvelope<T>).data;
}
