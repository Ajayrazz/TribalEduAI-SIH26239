import { FlaskConical } from "lucide-react";

/**
 * Always-visible DEMO notice (prompt §22, R§10.9) in the portal's saffron strip (D-058).
 * Uses the text-safe saffron (5.6:1 with white); the bright saffron is decorative only.
 */
export function DemoStrip({ text, children }: { text: string; children?: React.ReactNode }) {
  return (
    <div role="note" className="surface-dark bg-saffron-strong text-white">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-4 gap-y-2 px-4 py-2 text-sm sm:px-6">
        <p className="flex items-center gap-2 font-medium">
          <FlaskConical aria-hidden="true" className="size-4 shrink-0" />
          <span><span className="font-bold">DEMO</span> · {text}</span>
        </p>
        {children}
      </div>
    </div>
  );
}
