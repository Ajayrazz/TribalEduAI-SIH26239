import { Suspense } from "react";
import { notFound } from "next/navigation";
import { RequireAuth } from "@/components/auth/require-auth";
import { SchemeVersionEditor } from "@/components/admin/scheme-version-editor";
import { hasLocale } from "@/i18n/config";
import { getDictionary } from "@/i18n/dictionaries";

type Props = PageProps<"/[lang]/admin/schemes/versions/[id]">;

export default function Page(props: Props) {
  return (
    <Suspense fallback={<p className="text-muted-foreground">…</p>}>
      <Editor {...props} />
    </Suspense>
  );
}

async function Editor({ params }: Props) {
  const { lang, id } = await params;
  if (!hasLocale(lang)) notFound();
  const d = await getDictionary(lang);
  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-semibold tracking-tight">{d.schemeAdmin.title}</h1>
      <RequireAuth lang={lang} role="SCHEME_ADMIN" forbidden={d.errors.codes.FORBIDDEN}>
        <SchemeVersionEditor lang={lang} id={id} t={d.schemeAdmin} s={d.schemes} e={d.errors} />
      </RequireAuth>
    </div>
  );
}
