import Link from "next/link";
import { CheckCircle2 } from "lucide-react";
import { notFound } from "next/navigation";
import { buttonVariants } from "@/components/ui/button";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";
import { cn } from "@/lib/utils";

export default async function HomePage({ params }: PageProps<"/[lang]">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const dict = await getDictionary(lang);

  return (
    <div className="space-y-8">
      <section className="surface-dark overflow-hidden rounded-2xl bg-gradient-to-br from-navy to-navy-2 p-6 text-white shadow-sm sm:p-10">
        <p className="inline-flex rounded bg-white/15 px-2 py-0.5 text-xs font-semibold">{dict.home.heroLabel}</p>
        <h1 className="mt-4 max-w-3xl text-3xl font-bold tracking-tight text-balance sm:text-4xl">{dict.home.heading}</h1>
        <p className="mt-4 max-w-3xl text-lg text-white/85">{dict.home.intro}</p>
        <p className="mt-3 text-sm text-white/75">{dict.home.phaseNote}</p>
        <div className="mt-6 flex flex-wrap gap-3">
          <Link href={`/${lang}/schemes`} className={cn(buttonVariants({ size: "lg" }), "bg-white text-navy hover:bg-white/90")}>
            {dict.home.schemesLink}
          </Link>
          <Link href={`/${lang}/register`} className={cn(buttonVariants({ size: "lg", variant: "outline" }), "border-white/60 bg-transparent text-white hover:bg-white/10 hover:text-white")}>
            {dict.home.registerCta}
          </Link>
          <Link href={`/${lang}/system`} className={cn(buttonVariants({ size: "lg", variant: "ghost" }), "text-white hover:bg-white/10 hover:text-white")}>
            {dict.home.systemLink}
          </Link>
        </div>
      </section>

      <section aria-labelledby="principles" className="rounded-xl border bg-card p-6 shadow-xs">
        <h2 id="principles" className="text-lg font-semibold text-navy">{dict.home.principles.title}</h2>
        <ul className="mt-4 grid gap-3 sm:grid-cols-2">
          {dict.home.principles.items.map((item) => (
            <li key={item} className="flex gap-2 text-sm">
              <CheckCircle2 aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-success" />
              <span>{item}</span>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
