import type { ReactNode } from "react";
import { Card, CardContent, CardDescription, CardHeader } from "@/components/ui/card";

export function AuthShell({ title, intro, children }: { title: string; intro?: string; children: ReactNode }) {
  return (
    <div className="mx-auto max-w-md">
      <Card>
        <CardHeader className="space-y-2">
          <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
          {intro && <CardDescription>{intro}</CardDescription>}
        </CardHeader>
        <CardContent>{children}</CardContent>
      </Card>
    </div>
  );
}
