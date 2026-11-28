import { NextResponse, type NextRequest } from "next/server";
import { locales, negotiateLocale } from "@/i18n/config";

/** Redirects locale-less paths (e.g. "/") to "/<locale>/..." based on Accept-Language. */
export function proxy(request: NextRequest) {
  const { pathname } = request.nextUrl;
  const hasLocalePrefix = locales.some((l) => pathname === `/${l}` || pathname.startsWith(`/${l}/`));
  if (hasLocalePrefix) return;

  const locale = negotiateLocale(request.headers.get("accept-language"));
  request.nextUrl.pathname = `/${locale}${pathname}`;
  return NextResponse.redirect(request.nextUrl);
}

export const config = {
  // Skip API proxying, Next internals and static files.
  matcher: ["/((?!api|_next|.*\\..*).*)"],
};
