import { AlertTriangle, CheckCircle2, Clock, Loader2, XCircle } from "lucide-react";
import { cn } from "@/lib/utils";

type Tone = "success" | "warning" | "danger" | "info";

const TONE: Record<string, Tone> = {
  UP: "success",
  SUCCEEDED: "success",
  DEGRADED: "warning",
  PENDING: "info",
  DISPATCHING: "info",
  DISPATCHED: "info",
  DOWN: "danger",
  FAILED: "danger",
  DEAD: "danger",
  // scheme availability and version lifecycle
  OPEN: "success",
  UPCOMING: "info",
  CLOSED: "warning",
  PUBLISHED: "success",
  IN_REVIEW: "info",
  DRAFT: "warning",
  RETIRED: "danger",
};

const STYLES: Record<Tone, string> = {
  success: "bg-success-muted text-success",
  warning: "bg-warning-muted text-warning",
  danger: "bg-destructive-muted text-destructive",
  info: "bg-info-muted text-info",
};

const ICONS = {
  success: CheckCircle2,
  warning: AlertTriangle,
  danger: XCircle,
  info: Clock,
};

/** Status shown as text + icon + colour, never colour alone (R§9.5). */
export function StatusChip({ status, label, busy = false }: { status: string; label: string; busy?: boolean }) {
  const tone = TONE[status] ?? "info";
  const Icon = busy ? Loader2 : ICONS[tone];
  return (
    <span
      data-status={status}
      className={cn("inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-sm font-medium", STYLES[tone])}
    >
      <Icon aria-hidden="true" className={cn("size-4", busy && "animate-spin")} />
      {label}
    </span>
  );
}
