import { notFound } from "next/navigation";
import { SystemStatusPanel } from "@/components/system/system-status-panel";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

export default async function SystemPage({ params }: PageProps<"/[lang]/system">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const dict = await getDictionary(lang);

  return (
    <div className="space-y-6">
      <header className="space-y-2">
        <h1 className="text-2xl font-semibold tracking-tight">{dict.system.heading}</h1>
        <p className="text-muted-foreground">{dict.system.intro}</p>
      </header>
      <SystemStatusPanel lang={lang} labels={{ ...dict.system, status: dict.common.status }} />
    </div>
  );
}
