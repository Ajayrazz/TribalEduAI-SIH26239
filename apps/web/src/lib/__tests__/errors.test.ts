import { describe, expect, it, vi } from "vitest";
import { ApiError } from "../api";
import { applyFieldErrors, errorMessage } from "../errors";
import en from "../../i18n/dictionaries/en.json";
import hi from "../../i18n/dictionaries/hi.json";

describe("errorMessage", () => {
  it("maps API error codes to localised text", () => {
    const e = new ApiError(401, "INVALID_CREDENTIALS", "The email or password is incorrect.");
    expect(errorMessage(e, en.errors)).toBe(en.errors.codes.INVALID_CREDENTIALS);
    expect(errorMessage(e, hi.errors)).toBe(hi.errors.codes.INVALID_CREDENTIALS);
  });
  it("falls back to generic for unknown codes and to network text for non-API errors", () => {
    expect(errorMessage(new ApiError(500, "SOMETHING_NEW", "x"), en.errors)).toBe(en.errors.generic);
    expect(errorMessage(new TypeError("fetch failed"), en.errors)).toBe(en.errors.network);
  });
  it("covers every code the API can return for auth in both languages", () => {
    expect(Object.keys(hi.errors.codes).sort()).toEqual(Object.keys(en.errors.codes).sort());
  });
});

describe("applyFieldErrors", () => {
  it("applies only known fields", () => {
    const setError = vi.fn();
    const e = new ApiError(400, "VALIDATION_ERROR", "x", "t", [
      { field: "password", code: "WEAK_PASSWORD", message: "weak" },
      { field: "unknownField", code: "X", message: "y" },
    ]);
    expect(applyFieldErrors(e, setError, ["password"])).toBe(true);
    expect(setError).toHaveBeenCalledTimes(1);
    expect(setError).toHaveBeenCalledWith("password", { type: "server", message: "weak" });
  });
});
