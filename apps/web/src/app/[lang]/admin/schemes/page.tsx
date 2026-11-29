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
      <header className="space-y-2">
        <h1 className="text-2xl font-semibold tracking-tight">{d.schemeAdmin.title}</h1>
        <p className="text-muted-foreground">{d.schemeAdmin.intro}</p>
      </header>
      <RequireAuth lang={lang} role="SCHEME_ADMIN" forbidden={d.errors.codes.FORBIDDEN}>
        <AdminSchemes lang={lang} t={d.schemeAdmin} s={d.schemes} e={d.errors} />
      </RequireAuth>
    </div>
  );
}
