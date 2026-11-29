import { Suspense } from "react";
import { notFound } from "next/navigation";
import { ForgotPasswordForm } from "@/components/auth/auth-forms";
import { AuthShell } from "@/components/auth/auth-shell";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

export default async function Page({ params }: PageProps<"/[lang]/forgot-password">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const d = await getDictionary(lang);
  return (
    <AuthShell title={d.auth.forgot.title} intro={"intro" in d.auth.forgot ? (d.auth.forgot as { intro?: string }).intro : undefined}>
      {/* useSearchParams needs a Suspense boundary for static prerendering */}
      <Suspense fallback={null}>
        <ForgotPasswordForm lang={lang} t={d.auth} e={d.errors} />
      </Suspense>
    </AuthShell>
  );
}
