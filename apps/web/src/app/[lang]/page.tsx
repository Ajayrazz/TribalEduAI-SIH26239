import Link from "next/link";
import { CheckCircle2 } from "lucide-react";
import { notFound } from "next/navigation";
import { buttonVariants } from "@/components/ui/button";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

export default async function HomePage({ params }: PageProps<"/[lang]">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const dict = await getDictionary(lang);

  return (
    <div className="space-y-10">
      <section className="space-y-4">
        <h1 className="max-w-3xl text-3xl font-semibold tracking-tight text-balance sm:text-4xl">{dict.home.heading}</h1>
        <p className="max-w-3xl text-lg text-muted-foreground">{dict.home.intro}</p>
        <p className="text-sm text-muted-foreground">{dict.home.phaseNote}</p>
        <div className="flex flex-wrap gap-3">
          <Link href={`/${lang}/schemes`} className={buttonVariants({ size: "lg" })}>
            {dict.home.schemesLink}
          </Link>
          <Link href={`/${lang}/system`} className={buttonVariants({ size: "lg", variant: "outline" })}>
            {dict.home.systemLink}
          </Link>
        </div>
      </section>

      <section aria-labelledby="principles" className="rounded-xl border bg-card p-6">
        <h2 id="principles" className="text-lg font-semibold">
          {dict.home.principles.title}
        </h2>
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
