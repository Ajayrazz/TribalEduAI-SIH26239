import { PageHeader } from "@/components/layout/page-header";
import { notFound } from "next/navigation";
import { SchemeCatalogue } from "@/components/schemes/scheme-catalogue";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

export default async function Page({ params }: PageProps<"/[lang]/schemes">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const d = await getDictionary(lang);
  return (
    <div className="space-y-6">
      <PageHeader label={d.schemes.label} title={d.schemes.title} description={d.schemes.intro} />
      <SchemeCatalogue lang={lang} t={d.schemes} e={d.errors} />
    </div>
  );
}
