import { notFound } from "next/navigation";
import { RegisterForm } from "@/components/auth/auth-forms";
import { AuthShell } from "@/components/auth/auth-shell";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

export default async function Page({ params }: PageProps<"/[lang]/register">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const d = await getDictionary(lang);
  return (
    <AuthShell title={d.auth.register.title} intro={d.auth.register.intro}>
      <RegisterForm lang={lang} t={d.auth} e={d.errors} />
    </AuthShell>
  );
}
