import { Suspense } from "react";
import { notFound } from "next/navigation";
import { SchemeDetail } from "@/components/schemes/scheme-detail";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

type Props = PageProps<"/[lang]/schemes/[code]">;

/** Dynamic segment + search params are request-time data: read them inside a Suspense boundary (cacheComponents). */
export default function Page(props: Props) {
  return (
    <Suspense fallback={<p className="text-muted-foreground">…</p>}>
      <Detail {...props} />
    </Suspense>
  );
}

async function Detail({ params, searchParams }: Props) {
  const { lang, code } = await params;
  if (!hasLocale(lang)) notFound();
  const year = (await searchParams).year;
  const d = await getDictionary(lang);
  return <SchemeDetail lang={lang} code={code} year={typeof year === "string" ? year : undefined} t={d.schemes} e={d.errors} />;
}
