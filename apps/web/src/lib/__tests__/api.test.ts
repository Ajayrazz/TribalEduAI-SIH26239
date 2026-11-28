import { afterEach, describe, expect, it, vi } from "vitest";
import { ApiError, apiFetch, readCsrfToken } from "../api";

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = "XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/";
});

describe("readCsrfToken", () => {
  it("extracts and decodes the XSRF-TOKEN cookie", () => {
    expect(readCsrfToken("a=1; XSRF-TOKEN=abc%3D%3D; b=2")).toBe("abc==");
    expect(readCsrfToken("a=1")).toBeNull();
  });
});

describe("apiFetch", () => {
  it("unwraps the data envelope and sends CSRF header on mutations", async () => {
    document.cookie = "XSRF-TOKEN=tok123; path=/";
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ data: { ok: true }, meta: { traceId: "t1" } }), { status: 202 }),
    );
    vi.stubGlobal("fetch", fetchMock);

    await expect(apiFetch("/system/ai-roundtrip", { method: "POST" })).resolves.toEqual({ ok: true });
    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe("/api/v1/system/ai-roundtrip");
    expect(new Headers(init.headers).get("X-XSRF-TOKEN")).toBe("tok123");
  });

  it("maps the error envelope to ApiError", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue(
        new Response(
          JSON.stringify({ error: { code: "NOT_FOUND", message: "Job was not found.", fieldErrors: [], traceId: "t2" } }),
          { status: 404 },
        ),
      ),
    );
    const err = await apiFetch("/system/ai-roundtrip/x").catch((e) => e);
    expect(err).toBeInstanceOf(ApiError);
    expect(err).toMatchObject({ status: 404, code: "NOT_FOUND", traceId: "t2" });
  });
});
