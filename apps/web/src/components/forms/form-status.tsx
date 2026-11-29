import { Alert, AlertDescription } from "@/components/ui/alert";

/** Announces form-level success or error messages to screen readers. */
export function FormStatus({ error, success }: { error?: string | null; success?: string | null }) {
  return (
    <div aria-live="polite">
      {error && (
        <Alert variant="destructive">
          <AlertDescription>{error}</AlertDescription>
        </Alert>
      )}
      {success && (
        <Alert className="border-success/40 bg-success-muted text-success">
          <AlertDescription className="text-success">{success}</AlertDescription>
        </Alert>
      )}
    </div>
  );
}
