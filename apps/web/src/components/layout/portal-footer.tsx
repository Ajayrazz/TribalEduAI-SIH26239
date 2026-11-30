import Link from "next/link";
import type { Locale } from "@/i18n/config";
import type { Dictionary } from "@/i18n/dictionaries";

/** Navy footer (D-058) with honest credits: a student prototype, not a Government service (D-059). */
export function PortalFooter({ lang, dict }: { lang: Locale; dict: Dictionary }) {
  const f = dict.footer;
  return (
    <footer className="surface-dark mt-12 border-t-4 border-saffron bg-navy text-white">
      <div className="mx-auto grid max-w-6xl gap-8 px-4 py-10 sm:px-6 md:grid-cols-[2fr_1fr_1fr]">
        <section aria-labelledby="footer-about" className="space-y-2">
          <h2 id="footer-about" className="font-semibold">{f.aboutTitle}</h2>
          <p className="text-sm text-white/80">{f.about}</p>
        </section>
        <section aria-labelledby="footer-schemes" className="space-y-2">
          <h2 id="footer-schemes" className="text-xs font-semibold uppercase tracking-wider text-white/90">{f.schemesTitle}</h2>
          <p className="text-sm"><Link href={`/${lang}/schemes`} className="underline underline-offset-4 hover:text-white/80">{f.schemesBrowse}</Link></p>
          <p className="text-sm text-white/80">{f.schemesNote}</p>
        </section>
        <section aria-labelledby="footer-principles" className="space-y-2">
          <h2 id="footer-principles" className="text-xs font-semibold uppercase tracking-wider text-white/90">{f.principlesTitle}</h2>
          <ul className="space-y-1 text-sm text-white/80">
            {f.principles.map((p) => <li key={p}>{p}</li>)}
          </ul>
        </section>
      </div>
      <div className="border-t border-white/15">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-2 px-4 py-4 text-xs text-white/80 sm:px-6">
          <p>{f.copyright}</p>
          <Link href={`/${lang}/system`} className="underline underline-offset-4 hover:text-white">{f.status}</Link>
        </div>
      </div>
    </footer>
  );
}
