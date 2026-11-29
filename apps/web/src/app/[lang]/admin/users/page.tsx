import { notFound } from "next/navigation";
import { AdminUsers } from "@/components/admin/admin-users";
import { RequireAuth } from "@/components/auth/require-auth";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

export default async function Page({ params }: PageProps<"/[lang]/admin/users">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const d = await getDictionary(lang);
  return (
    <div className="space-y-6">
      <header className="space-y-2">
        <h1 className="text-2xl font-semibold tracking-tight">{d.admin.title}</h1>
        <p className="text-muted-foreground">{d.admin.intro}</p>
      </header>
      <RequireAuth lang={lang} role="SYSTEM_ADMIN" forbidden={d.errors.codes.FORBIDDEN}>
        <AdminUsers t={d.admin} e={d.errors} />
      </RequireAuth>
    </div>
  );
}
