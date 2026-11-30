import type { Locale } from "@/i18n/config";

/** Types mirroring the scheme API (docs/api/openapi.json). Scheme content is bilingual: every label has _en and _hi. */

export type Verification = "VERIFIED_FROM_SOURCE" | "NEEDS_VERIFICATION";
export type Availability = "OPEN" | "UPCOMING" | "CLOSED";
export type VersionStatus = "DRAFT" | "IN_REVIEW" | "PUBLISHED" | "RETIRED";
export type SourceCite = { ref: string; section?: string; page?: string };
export type Bilingual = Record<string, unknown>;

export type CatalogueItem = {
  schemeCode: string; nameEn: string; nameHi: string; summaryEn: string | null; summaryHi: string | null;
  category: "SCHOLARSHIP" | "FELLOWSHIP"; administeredBy: "STATE" | "MINISTRY"; academicYear: string; versionNo: number;
  versionId: string; opensOn: string | null; closesOn: string | null; availability: Availability; demo: boolean; unverifiedRules: number;
  criteria: Criterion[]; benefit: Benefit | null;
};
export type Criterion = { id: string; labelEn: string; labelHi: string; severity: "MANDATORY" | "ADVISORY"; verification: Verification };

export type Rule = Bilingual & {
  id: string; severity: "MANDATORY" | "ADVISORY"; verification: Verification; source: SourceCite; expression: unknown;
};
export type Param = { value: unknown; verification: Verification; source: SourceCite; unit?: string; note_en?: string };
export type RuleSet = { dslVersion: string; params: Record<string, Param>; rules: Rule[] };
export type DocumentRequirement = Bilingual & {
  code: string; requirement: "REQUIRED" | "CONDITIONAL" | "OPTIONAL"; acceptedTypes: string[]; maxSizeMb: number; source: SourceCite;
};
export type Stage = Bilingual & { code: string; role: string; canReject: boolean; source: SourceCite };
export type Benefit = Bilingual & { verification: Verification; source: SourceCite };
export type SchemeConfig = Bilingual & { benefits?: Benefit[]; links?: (Bilingual & { url: string })[] };

export type CatalogueDetail = {
  item: CatalogueItem; descriptionEn: string; descriptionHi: string; ownerDepartment: string; config: SchemeConfig;
  documentRequirements: DocumentRequirement[]; workflowStages: Stage[]; rules: RuleSet; sourceRef: string | null;
  sourceUri: string | null; sourceChecksum: string | null; publishedAt: string; contentHash: string; otherYears: CatalogueItem[];
};

export type Issue = { path: string; message: string };
export type Review = { action: string; actorEmail: string | null; notes: string | null; actedAt: string };
export type VersionSummary = { id: string; academicYear: string; versionNo: number; status: VersionStatus; publishedAt: string | null };
export type SchemeSummary = {
  id: string; code: string; nameEn: string; nameHi: string; category: string; administeredBy: string; demo: boolean; versions: VersionSummary[];
};
export type VersionView = {
  id: string; schemeId: string; schemeCode: string; schemeNameEn: string; schemeNameHi: string; academicYear: string; versionNo: number;
  status: VersionStatus; opensOn: string | null; closesOn: string | null; sourceRef: string | null; sourceUri: string | null;
  sourceChecksum: string | null; config: unknown; formSchema: unknown; documentRequirements: unknown; workflowStages: unknown; rules: unknown;
  rulesHash: string | null; contentHash: string | null; demo: boolean; createdByEmail: string | null; submittedByEmail: string | null;
  approvedByEmail: string | null; submittedAt: string | null; publishedAt: string | null; retiredAt: string | null; rowVersion: number;
  unverifiedRules: number; unverifiedParams: number; reviews: Review[]; readiness: { valid: boolean; issues: Issue[] };
};

/** Picks the localised variant of a bilingual field (`label_en` / `label_hi`), falling back to English. */
export function loc(obj: Bilingual | null | undefined, key: string, lang: Locale): string {
  if (!obj) return "";
  const v = obj[`${key}_${lang}`] ?? obj[`${key}_en`];
  return typeof v === "string" ? v : "";
}

/** Same for camelCase API fields (`nameEn` / `nameHi`). */
export function locCamel(obj: Record<string, unknown>, key: string, lang: Locale): string {
  const v = obj[`${key}${lang === "hi" ? "Hi" : "En"}`] ?? obj[`${key}En`];
  return typeof v === "string" ? v : "";
}

export function citation(s: SourceCite | undefined, t: { section: string; page: string }): string {
  if (!s) return "";
  return [s.ref, s.section ? `${t.section} ${s.section}` : null, s.page ? `${t.page} ${s.page}` : null].filter(Boolean).join(", ");
}

/** Formats an ISO date (yyyy-mm-dd) for display without timezone shifts. */
export function formatDate(iso: string | null, lang: Locale): string {
  if (!iso) return "—";
  const [y, m, d] = iso.slice(0, 10).split("-").map(Number);
  return new Date(Date.UTC(y, m - 1, d)).toLocaleDateString(lang === "hi" ? "hi-IN" : "en-IN", {
    day: "numeric", month: "long", year: "numeric", timeZone: "UTC",
  });
}
