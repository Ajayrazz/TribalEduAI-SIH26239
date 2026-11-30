import { PageHeader } from "@/components/layout/page-header";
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
      <PageHeader label={d.admin.label} title={d.admin.title} description={d.admin.intro} />
      <RequireAuth lang={lang} role="SYSTEM_ADMIN" forbidden={d.errors.codes.FORBIDDEN}>
        <AdminUsers t={d.admin} e={d.errors} />
      </RequireAuth>
    </div>
  );
}
