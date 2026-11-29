import { Suspense } from "react";
import { notFound } from "next/navigation";
import { ResetPasswordForm } from "@/components/auth/auth-forms";
import { AuthShell } from "@/components/auth/auth-shell";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

export default async function Page({ params }: PageProps<"/[lang]/reset-password">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const d = await getDictionary(lang);
  return (
    <AuthShell title={d.auth.reset.title} intro={"intro" in d.auth.reset ? (d.auth.reset as { intro?: string }).intro : undefined}>
      {/* useSearchParams needs a Suspense boundary for static prerendering */}
      <Suspense fallback={null}>
        <ResetPasswordForm lang={lang} t={d.auth} e={d.errors} />
      </Suspense>
    </AuthShell>
  );
}
