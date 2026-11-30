import type { ReactNode } from "react";

export type InfoRow = { label: string; value: ReactNode; mono?: boolean };

/** Information card (reference design p.11): titled card with label/value rows; empty values are shown as a muted placeholder. */
export function InfoCard({ title, icon, rows, empty, footer }: { title: string; icon?: ReactNode; rows: InfoRow[]; empty: string; footer?: ReactNode }) {
  return (
    <section className="rounded-xl border bg-card p-5 shadow-xs">
      <h2 className="flex items-center gap-2 font-semibold text-navy">{icon}{title}</h2>
      <dl className="mt-4 grid gap-3">
        {rows.map((r) => (
          <div key={r.label}>
            <dt className="text-xs text-muted-foreground">{r.label}</dt>
            {r.value === null || r.value === undefined || r.value === "" ? (
              <dd className="text-sm text-muted-foreground">{empty}</dd>
            ) : (
              <dd className={r.mono ? "font-mono text-sm font-medium" : "text-sm font-semibold"}>{r.value}</dd>
            )}
          </div>
        ))}
      </dl>
      {footer && <div className="mt-4 border-t pt-3 text-xs text-muted-foreground">{footer}</div>}
    </section>
  );
}
