import { Suspense } from "react";
import { notFound } from "next/navigation";
import { LoginForm } from "@/components/auth/auth-forms";
import { AuthShell } from "@/components/auth/auth-shell";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

export default async function Page({ params }: PageProps<"/[lang]/login">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const d = await getDictionary(lang);
  return (
    <AuthShell title={d.auth.login.title} intro={"intro" in d.auth.login ? (d.auth.login as { intro?: string }).intro : undefined}>
      {/* useSearchParams needs a Suspense boundary for static prerendering */}
      <Suspense fallback={null}>
        <LoginForm lang={lang} t={d.auth} e={d.errors} />
      </Suspense>
    </AuthShell>
  );
}
