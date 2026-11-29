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
      <header className="space-y-2">
        <h1 className="text-2xl font-semibold tracking-tight">{d.schemes.title}</h1>
        <p className="text-muted-foreground">{d.schemes.intro}</p>
      </header>
      <SchemeCatalogue lang={lang} t={d.schemes} e={d.errors} />
    </div>
  );
}
