"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { RefreshCw, Send } from "lucide-react";
import { Alert, AlertDescription } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { StatusChip } from "@/components/system/status-chip";
import type { Dictionary } from "@/i18n/dictionaries";
import type { Locale } from "@/i18n/config";
import { apiFetch } from "@/lib/api";

type ComponentStatus = { status: "UP" | "DOWN"; latencyMs: number };
type SystemStatus = {
  service: string;
  version: string;
  environment: string;
  demoMode: boolean;
  status: "UP" | "DEGRADED";
  components: Record<string, ComponentStatus>;
  checkedAt: string;
};
type RoundTrip = {
  jobId: string;
  status: string;
  attempts: number;
  result: Record<string, unknown> | null;
  lastError: string | null;
  completedAt: string | null;
};

type Labels = Dictionary["system"] & { status: Dictionary["common"]["status"] };

const POLL_MS = 1000;
const POLL_LIMIT = 20;
const TERMINAL = new Set(["SUCCEEDED", "FAILED", "DEAD"]);

export function SystemStatusPanel({ lang, labels }: { lang: Locale; labels: Labels }) {
  const [status, setStatus] = useState<SystemStatus | null>(null);
  const [loadError, setLoadError] = useState(false);
  const [loading, setLoading] = useState(true);
  const [trip, setTrip] = useState<RoundTrip | null>(null);
  const [tripRunning, setTripRunning] = useState(false);
  const [tripTimedOut, setTripTimedOut] = useState(false);
  const cancelled = useRef(false);

  const statusLabel = (s: string) => labels.status[s as keyof typeof labels.status] ?? s;
  const fmtTime = (iso: string) => new Intl.DateTimeFormat(lang === "hi" ? "hi-IN" : "en-IN", { dateStyle: "medium", timeStyle: "medium" }).format(new Date(iso));

  // Only sets state after the request settles, so it is safe to call from an effect.
  const fetchStatus = useCallback(async () => {
    try {
      setStatus(await apiFetch<SystemStatus>("/system/status"));
      setLoadError(false);
    } catch {
      setLoadError(true);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    cancelled.current = false;
    apiFetch<SystemStatus>("/system/status")
      .then((s) => {
        if (active) {
          setStatus(s);
          setLoadError(false);
        }
      })
      .catch(() => active && setLoadError(true))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
      cancelled.current = true;
    };
  }, []);

  function refresh() {
    setLoading(true);
    void fetchStatus();
  }

  async function runRoundTrip() {
    setTripRunning(true);
    setTripTimedOut(false);
    try {
      let current = await apiFetch<RoundTrip>("/system/ai-roundtrip", { method: "POST" });
      setTrip(current);
      for (let i = 0; i < POLL_LIMIT && !TERMINAL.has(current.status) && !cancelled.current; i++) {
        await new Promise((r) => setTimeout(r, POLL_MS));
        current = await apiFetch<RoundTrip>(`/system/ai-roundtrip/${current.jobId}`);
        setTrip(current);
      }
      if (!TERMINAL.has(current.status)) setTripTimedOut(true);
    } catch {
      setLoadError(true);
    } finally {
      setTripRunning(false);
    }
  }

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader className="flex flex-row flex-wrap items-center justify-between gap-3">
          <div className="space-y-1">
            <CardTitle>{labels.overall}</CardTitle>
            {status && (
              <CardDescription>
                {labels.environment}: {status.environment} · {labels.version}: {status.version} · {labels.checkedAt}:{" "}
                {fmtTime(status.checkedAt)}
              </CardDescription>
            )}
          </div>
          <div className="flex items-center gap-3">
            {status && <StatusChip status={status.status} label={statusLabel(status.status)} />}
            <Button variant="outline" onClick={refresh} disabled={loading}>
              <RefreshCw aria-hidden="true" className={loading ? "animate-spin" : undefined} />
              {labels.refresh}
            </Button>
          </div>
        </CardHeader>
        <CardContent>
          <div aria-live="polite" aria-busy={loading}>
            {loading && !status && <p className="text-muted-foreground">{labels.loading}</p>}
            {loadError && (
              <Alert variant="destructive">
                <AlertDescription>{labels.loadError}</AlertDescription>
              </Alert>
            )}
          </div>
          {status && (
            <ul className="divide-y">
              {Object.entries(status.components).map(([name, c]) => (
                <li key={name} className="flex flex-wrap items-center justify-between gap-2 py-3">
                  <span className="font-medium">{labels.components[name as keyof typeof labels.components] ?? name}</span>
                  <span className="flex items-center gap-3">
                    <span className="text-sm tabular-nums text-muted-foreground">
                      {labels.latency.replace("{ms}", String(c.latencyMs))}
                    </span>
                    <StatusChip status={c.status} label={statusLabel(c.status)} />
                  </span>
                </li>
              ))}
            </ul>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>{labels.roundTrip.title}</CardTitle>
          <CardDescription>{labels.roundTrip.description}</CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <Button onClick={() => void runRoundTrip()} disabled={tripRunning}>
            <Send aria-hidden="true" />
            {tripRunning ? labels.roundTrip.running : labels.roundTrip.run}
          </Button>
          <div aria-live="polite">
            {trip && (
              <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-sm">
                <dt className="text-muted-foreground">{labels.roundTrip.result}</dt>
                <dd>
                  <StatusChip
                    status={trip.status}
                    label={statusLabel(trip.status)}
                    busy={tripRunning && !TERMINAL.has(trip.status)}
                  />
                </dd>
                <dt className="text-muted-foreground">{labels.roundTrip.attempts}</dt>
                <dd className="tabular-nums">{trip.attempts}</dd>
                {trip.result && (
                  <>
                    <dt className="text-muted-foreground">JSON</dt>
                    <dd>
                      <pre className="overflow-x-auto rounded-md bg-muted p-3 font-mono text-xs">
                        {JSON.stringify(trip.result, null, 2)}
                      </pre>
                    </dd>
                  </>
                )}
              </dl>
            )}
            {tripTimedOut && <p className="mt-2 text-sm text-warning">{labels.roundTrip.timeout}</p>}
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
