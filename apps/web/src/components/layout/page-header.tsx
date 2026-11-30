import type { ReactNode } from "react";

/** Page heading block from the reference design: small label chip, title, description and an optional primary action. */
export function PageHeader({ label, title, description, action }: { label?: string; title: string; description?: string; action?: ReactNode }) {
  return (
    <header className="flex flex-col gap-4 rounded-xl border bg-card p-5 shadow-xs sm:flex-row sm:items-center sm:justify-between sm:p-6">
      <div className="space-y-1.5">
        {label && <p className="inline-flex rounded bg-navy px-2 py-0.5 text-xs font-semibold text-white">{label}</p>}
        <h1 className="text-2xl font-bold tracking-tight [overflow-wrap:anywhere] text-navy sm:text-[1.625rem]">{title}</h1>
        {description && <p className="max-w-3xl text-muted-foreground">{description}</p>}
      </div>
      {action && <div className="shrink-0">{action}</div>}
    </header>
  );
}
