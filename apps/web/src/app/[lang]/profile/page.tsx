import { notFound } from "next/navigation";
import { PageHeader } from "@/components/layout/page-header";
import { RequireAuth } from "@/components/auth/require-auth";
import { ProfileForm } from "@/components/profile/profile-form";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

export default async function Page({ params }: PageProps<"/[lang]/profile">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const d = await getDictionary(lang);
  return (
    <div className="space-y-6">
      <PageHeader label={d.profile.label} title={d.profile.title} description={d.profile.intro} />
      <RequireAuth lang={lang} role="APPLICANT" forbidden={d.errors.codes.FORBIDDEN}>
        <ProfileForm lang={lang} t={d.profile} e={d.errors} />
      </RequireAuth>
    </div>
  );
}
