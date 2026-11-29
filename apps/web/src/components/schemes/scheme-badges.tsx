import { AlertTriangle, BadgeCheck } from "lucide-react";
import type { Verification } from "@/lib/schemes";

/** Verification state as text + icon (never colour alone). */
export function VerificationBadge({ v, t }: { v: Verification; t: { verified: string; needsVerification: string } }) {
  return v === "VERIFIED_FROM_SOURCE" ? (
    <span data-verification={v} className="inline-flex items-center gap-1 rounded-full bg-success-muted px-2 py-0.5 text-xs font-medium text-success">
      <BadgeCheck aria-hidden="true" className="size-3.5" />{t.verified}
    </span>
  ) : (
    <span data-verification={v} className="inline-flex items-center gap-1 rounded-full bg-warning-muted px-2 py-0.5 text-xs font-medium text-warning">
      <AlertTriangle aria-hidden="true" className="size-3.5" />{t.needsVerification}
    </span>
  );
}

export function DemoTag({ label }: { label: string }) {
  return <span className="rounded bg-notice px-1.5 text-xs font-medium text-notice-foreground">{label}</span>;
}
