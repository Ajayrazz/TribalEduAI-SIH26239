import { Suspense } from "react";
import Link from "next/link";
import { GraduationCap } from "lucide-react";
import { AuthMenu } from "@/components/auth/auth-menu";
import { LanguageSwitcher } from "@/components/layout/language-switcher";
import { PrimaryNavigation } from "@/components/layout/primary-navigation";
import type { Locale } from "@/i18n/config";
import type { Dictionary } from "@/i18n/dictionaries";

/**
 * Portal identity row + navy navigation bar (docs/ui/DESIGN-SYSTEM.md). Prototype branding only (D-059):
 * no Government emblem, ministry name or NIC credit; the badge states this is not an official service.
 */
export function PortalHeader({ lang, dict }: { lang: Locale; dict: Dictionary }) {
  return (
    <header>
      <div className="h-1 bg-saffron" aria-hidden="true" />
      <div className="border-b bg-card">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3 sm:px-6">
          <Link href={`/${lang}`} className="flex items-center gap-3 rounded-md md:min-w-0 md:flex-1 md:overflow-hidden">
            <span className="grid size-10 shrink-0 place-items-center rounded-lg bg-navy text-white">
              <GraduationCap aria-hidden="true" className="size-5" />
            </span>
            <span className="leading-tight md:min-w-0">
              <span className="flex flex-wrap items-center gap-2">
                <span className="text-lg font-bold tracking-tight text-navy">{dict.common.appName}</span>
                <span className="rounded border border-saffron-strong/40 bg-warning-muted px-1.5 py-0.5 text-[0.6875rem] font-semibold uppercase tracking-wide text-saffron-strong">
                  {dict.common.psBadge}
                </span>
              </span>
              <span className="block text-xs text-muted-foreground md:truncate">
                {dict.common.tagline} · <span className="font-medium">{dict.common.prototypeBadge}</span>, {dict.common.notOfficial}
              </span>
            </span>
          </Link>
          <div className="flex flex-wrap items-center gap-2 md:shrink-0">
            {/* useSearchParams needs a Suspense boundary for static prerendering */}
            <Suspense fallback={null}>
              <LanguageSwitcher lang={lang} label={dict.common.language} />
            </Suspense>
            <AuthMenu lang={lang} t={dict.nav} roles={dict.admin.roles} />
          </div>
        </div>
      </div>
      {/* usePathname (active item) is request data on dynamic routes: render inside Suspense; the fallback keeps the bar's height. */}
      <Suspense fallback={<div className="surface-dark h-11 bg-navy md:h-12" aria-hidden="true" />}>
        <PrimaryNavigation lang={lang} t={dict.nav} />
      </Suspense>
    </header>
  );
}
