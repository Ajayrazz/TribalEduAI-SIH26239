import { notFound } from "next/navigation";
import { AccountDashboard } from "@/components/auth/account-dashboard";
import { RequireAuth } from "@/components/auth/require-auth";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

export default async function Page({ params }: PageProps<"/[lang]/account">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const d = await getDictionary(lang);
  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-semibold tracking-tight">{d.account.title}</h1>
      <RequireAuth lang={lang} forbidden={d.errors.codes.FORBIDDEN}>
        <AccountDashboard lang={lang} t={d.account} roles={d.admin.roles} />
      </RequireAuth>
    </div>
  );
}
