import { describe, expect, it } from "vitest";
import en from "../dictionaries/en.json";
import hi from "../dictionaries/hi.json";
import { negotiateLocale } from "../config";

function keyPaths(obj: unknown, prefix = ""): string[] {
  if (Array.isArray(obj)) return [`${prefix}[${obj.length}]`];
  if (obj && typeof obj === "object") {
    return Object.entries(obj).flatMap(([k, v]) => keyPaths(v, prefix ? `${prefix}.${k}` : k));
  }
  return [prefix];
}

describe("dictionaries", () => {
  it("Hindi has exactly the same keys as English (no missing translations)", () => {
    expect(keyPaths(hi).sort()).toEqual(keyPaths(en).sort());
  });

  it("every Hindi string is non-empty", () => {
    const values = JSON.stringify(hi).match(/"[^"]*"/g) ?? [];
    expect(values).not.toContain('""');
  });
});

describe("negotiateLocale", () => {
  it.each([
    [null, "en"],
    ["hi-IN,hi;q=0.9,en;q=0.8", "hi"],
    ["en-US,en;q=0.9", "en"],
    ["fr-FR,hi;q=0.5", "hi"],
    ["de,fr", "en"],
    ["en;q=0.4,hi;q=0.8", "hi"],
  ])("%s -> %s", (header, expected) => {
    expect(negotiateLocale(header)).toBe(expected);
  });
});
