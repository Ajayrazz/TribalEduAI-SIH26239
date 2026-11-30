import { PageHeader } from "@/components/layout/page-header";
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
      <PageHeader label={dict.system.label} title={dict.system.heading} description={dict.system.intro} />
      <SystemStatusPanel lang={lang} labels={{ ...dict.system, status: dict.common.status }} />
    </div>
  );
}
