"use client";

import Link from "next/link";
import { usePathname, useSearchParams } from "next/navigation";
import { locales, localeNames, type Locale } from "@/i18n/config";

/** Switches language while keeping the user on the same page (and query), so no progress is lost. */
export function LanguageSwitcher({ lang, label }: { lang: Locale; label: string }) {
  const path = usePathname() ?? `/${lang}`;
  const query = useSearchParams()?.toString();
  const rest = path.replace(/^\/(en|hi)(?=\/|$)/, "");
  return (
    <nav aria-label={label}>
      <ul className="flex gap-1 text-sm">
        {locales.map((l) => (
          <li key={l}>
            <Link
              href={`/${l}${rest}${query ? `?${query}` : ""}`}
              hrefLang={l}
              lang={l}
              aria-current={l === lang ? "true" : undefined}
              className="rounded-md px-2.5 py-1.5 hover:bg-muted aria-[current=true]:bg-secondary aria-[current=true]:font-semibold aria-[current=true]:text-secondary-foreground"
            >
              {localeNames[l]}
            </Link>
          </li>
        ))}
      </ul>
    </nav>
  );
}
