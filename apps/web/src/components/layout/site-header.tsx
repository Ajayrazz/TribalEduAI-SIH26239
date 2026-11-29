import { Suspense } from "react";
import Link from "next/link";
import { GraduationCap } from "lucide-react";
import { AuthMenu } from "@/components/auth/auth-menu";
import { LanguageSwitcher } from "@/components/layout/language-switcher";
import type { Locale } from "@/i18n/config";
import type { Dictionary } from "@/i18n/dictionaries";

export function SiteHeader({ lang, dict }: { lang: Locale; dict: Dictionary }) {
  return (
    <header className="border-b bg-card">
      <div className="mx-auto flex max-w-5xl flex-wrap items-center justify-between gap-3 px-4 py-3 sm:px-6">
        <Link href={`/${lang}`} className="flex items-center gap-2 rounded-md">
          <span className="grid size-9 place-items-center rounded-lg bg-primary text-primary-foreground">
            <GraduationCap aria-hidden="true" className="size-5" />
          </span>
          <span className="leading-tight">
            <span className="block text-base font-semibold">{dict.common.appName}</span>
            <span className="block text-xs text-muted-foreground">{dict.common.tagline}</span>
          </span>
        </Link>
        <div className="flex flex-wrap items-center gap-3">
          <Link href={`/${lang}/schemes`} className="rounded-md px-2 py-1.5 text-sm font-medium hover:bg-muted">{dict.nav.schemes}</Link>
          <AuthMenu lang={lang} t={dict.nav} />
          {/* useSearchParams needs a Suspense boundary for static prerendering */}
          <Suspense fallback={null}>
            <LanguageSwitcher lang={lang} label={dict.common.language} />
          </Suspense>
        </div>
      </div>
    </header>
  );
}
