import { PageHeader } from "@/components/layout/page-header";
import { notFound } from "next/navigation";
import { AdminSchemes } from "@/components/admin/admin-schemes";
import { RequireAuth } from "@/components/auth/require-auth";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

export default async function Page({ params }: PageProps<"/[lang]/admin/schemes">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const d = await getDictionary(lang);
  return (
    <div className="space-y-6">
      <PageHeader label={d.schemeAdmin.label} title={d.schemeAdmin.title} description={d.schemeAdmin.intro} />
      <RequireAuth lang={lang} role="SCHEME_ADMIN" forbidden={d.errors.codes.FORBIDDEN}>
        <AdminSchemes lang={lang} t={d.schemeAdmin} s={d.schemes} e={d.errors} />
      </RequireAuth>
    </div>
  );
}
