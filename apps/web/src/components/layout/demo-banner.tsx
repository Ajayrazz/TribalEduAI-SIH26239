import { FlaskConical } from "lucide-react";

/** Always-visible notice that the environment holds synthetic data only (prompt §22, R§10.9). */
export function DemoBanner({ text }: { text: string }) {
  return (
    <div role="note" className="bg-notice text-notice-foreground">
      <p className="mx-auto flex max-w-5xl items-center gap-2 px-4 py-2 text-sm font-medium sm:px-6">
        <FlaskConical aria-hidden="true" className="size-4 shrink-0" />
        <span>
          <span className="font-semibold">DEMO</span> · {text}
        </span>
      </p>
    </div>
  );
}
