import { cloneElement, isValidElement, type ReactElement, type ReactNode } from "react";
import { Label } from "@/components/ui/label";

/**
 * Accessible field wrapper: persistent label, hint and error linked with aria-describedby (R§9.5 Forms; WCAG 1.3.1, 3.3.1, 3.3.2).
 * Required fields get aria-required on the control (announced by screen readers); the visual "*" sits outside the
 * <label> so the accessible name stays exactly the label text.
 * The child control must use id={id} and aria-describedby={describedBy(id, hint, error)}.
 */
export function FormField({
  id, label, hint, error, children, required = false,
}: { id: string; label: string; hint?: string; error?: string; children: ReactNode; required?: boolean }) {
  const control = required && isValidElement(children)
    ? cloneElement(children as ReactElement<{ "aria-required"?: boolean }>, { "aria-required": true })
    : children;
  return (
    <div className="space-y-1.5">
      <div className="flex items-baseline gap-1">
        <Label htmlFor={id} className="text-sm font-medium">{label}</Label>
        {required && <span aria-hidden="true" className="text-sm text-destructive">*</span>}
      </div>
      {control}
      {hint && <p id={`${id}-hint`} className="text-xs text-muted-foreground">{hint}</p>}
      {error && (
        <p id={`${id}-error`} role="alert" className="text-sm font-medium text-destructive">
          {error}
        </p>
      )}
    </div>
  );
}

export function describedBy(id: string, hint?: string, error?: string) {
  return [hint ? `${id}-hint` : null, error ? `${id}-error` : null].filter(Boolean).join(" ") || undefined;
}

export const inputClass = "h-10 text-base";
export const selectClass =
  "h-10 w-full rounded-lg border border-input bg-background px-2.5 text-base outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 aria-invalid:border-destructive";
