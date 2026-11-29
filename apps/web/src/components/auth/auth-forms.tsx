"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { FormField, describedBy, inputClass, selectClass } from "@/components/forms/form-field";
import { FormStatus } from "@/components/forms/form-status";
import type { Dictionary } from "@/i18n/dictionaries";
import type { Locale } from "@/i18n/config";
import { apiPost, ApiError } from "@/lib/api";
import { applyFieldErrors, errorMessage } from "@/lib/errors";
import { useSession, type Me } from "@/lib/session";

type AuthDict = Dictionary["auth"];
type ErrDict = Dictionary["errors"];
type Props = { lang: Locale; t: AuthDict; e: ErrDict };

const email = (e: ErrDict) => z.string().trim().min(1, e.required).email(e.invalidEmail).max(254);
const password = (e: ErrDict) => z.string().min(10, e.passwordMin).max(128);
const code = (e: ErrDict) => z.string().trim().regex(/^\d{6}$/, e.codeFormat);

/** Only allow same-site relative redirects after login (no open redirect). */
function safeNext(next: string | null, lang: Locale) {
  return next && next.startsWith(`/${lang}/`) && !next.startsWith("//") ? next : `/${lang}/account`;
}

export function RegisterForm({ lang, t, e }: Props) {
  const router = useRouter();
  const [formError, setFormError] = useState<string | null>(null);
  const schema = z
    .object({ email: email(e), password: password(e), confirm: z.string(), locale: z.enum(["en", "hi"]) })
    .refine((v) => v.password === v.confirm, { path: ["confirm"], message: e.passwordMismatch });
  type Values = z.infer<typeof schema>;
  const { register, handleSubmit, setError, formState } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { locale: lang },
  });
  const err = formState.errors;

  const onSubmit = handleSubmit(async (v) => {
    setFormError(null);
    try {
      await apiPost("/auth/register", { email: v.email, password: v.password, locale: v.locale });
      router.push(`/${lang}/verify-email?email=${encodeURIComponent(v.email)}`);
    } catch (ex) {
      if (!applyFieldErrors(ex, setError as never, ["email", "password"])) setFormError(errorMessage(ex, e));
      else setFormError(e.summary);
    }
  });

  return (
    <form onSubmit={onSubmit} noValidate className="space-y-4">
      <FormStatus error={formError} />
      <FormField id="email" label={t.register.email} error={err.email?.message} required>
        <Input id="email" type="email" autoComplete="email" className={inputClass} aria-invalid={!!err.email}
               aria-describedby={describedBy("email", undefined, err.email?.message)} {...register("email")} />
      </FormField>
      <FormField id="password" label={t.register.password} hint={t.register.passwordHint} error={err.password?.message} required>
        <Input id="password" type="password" autoComplete="new-password" className={inputClass} aria-invalid={!!err.password}
               aria-describedby={describedBy("password", t.register.passwordHint, err.password?.message)} {...register("password")} />
      </FormField>
      <FormField id="confirm" label={t.register.confirmPassword} error={err.confirm?.message} required>
        <Input id="confirm" type="password" autoComplete="new-password" className={inputClass} aria-invalid={!!err.confirm}
               aria-describedby={describedBy("confirm", undefined, err.confirm?.message)} {...register("confirm")} />
      </FormField>
      <FormField id="locale" label={t.register.language}>
        <select id="locale" className={selectClass} {...register("locale")}>
          <option value="en">English</option>
          <option value="hi">हिन्दी</option>
        </select>
      </FormField>
      <Button type="submit" size="lg" className="w-full" disabled={formState.isSubmitting}>{t.register.submit}</Button>
      <p className="text-sm text-muted-foreground">{t.register.officerNote}</p>
      <p className="text-sm">
        {t.register.haveAccount} <Link className="font-medium text-primary underline" href={`/${lang}/login`}>{t.login.submit}</Link>
      </p>
    </form>
  );
}

export function VerifyEmailForm({ lang, t, e }: Props) {
  const router = useRouter();
  const params = useSearchParams();
  const [status, setStatus] = useState<{ error?: string | null; success?: string | null }>({});
  const schema = z.object({ email: email(e), code: code(e) });
  type Values = z.infer<typeof schema>;
  const { register, handleSubmit, getValues, formState } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { email: params.get("email") ?? "" },
  });
  const err = formState.errors;

  const onSubmit = handleSubmit(async (v) => {
    setStatus({});
    try {
      await apiPost("/auth/verify-email", v);
      router.push(`/${lang}/login?verified=1&email=${encodeURIComponent(v.email)}`);
    } catch (ex) {
      setStatus({ error: errorMessage(ex, e) });
    }
  });

  async function resend() {
    const em = getValues("email");
    if (!em) return;
    try {
      await apiPost("/auth/resend-verification", { email: em });
      setStatus({ success: t.verify.resent });
    } catch (ex) {
      setStatus({ error: errorMessage(ex, e) });
    }
  }

  return (
    <form onSubmit={onSubmit} noValidate className="space-y-4">
      <p className="text-sm text-muted-foreground">{t.verify.demoMail}</p>
      <FormStatus error={status.error} success={status.success} />
      <FormField id="email" label={t.verify.email} error={err.email?.message} required>
        <Input id="email" type="email" autoComplete="email" className={inputClass} aria-invalid={!!err.email}
               aria-describedby={describedBy("email", undefined, err.email?.message)} {...register("email")} />
      </FormField>
      <FormField id="code" label={t.verify.code} error={err.code?.message} required>
        <Input id="code" inputMode="numeric" autoComplete="one-time-code" maxLength={6} className={`${inputClass} tracking-[0.4em]`}
               aria-invalid={!!err.code} aria-describedby={describedBy("code", undefined, err.code?.message)} {...register("code")} />
      </FormField>
      <Button type="submit" size="lg" className="w-full" disabled={formState.isSubmitting}>{t.verify.submit}</Button>
      <Button type="button" variant="outline" className="w-full" onClick={() => void resend()}>{t.verify.resend}</Button>
    </form>
  );
}

export function LoginForm({ lang, t, e }: Props) {
  const router = useRouter();
  const params = useSearchParams();
  const { setMe } = useSession();
  const [formError, setFormError] = useState<string | null>(null);
  const [notVerified, setNotVerified] = useState(false);
  const schema = z.object({ email: email(e), password: z.string().min(1, e.required).max(128) });
  type Values = z.infer<typeof schema>;
  const { register, handleSubmit, getValues, formState } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { email: params.get("email") ?? "" },
  });
  const err = formState.errors;

  const onSubmit = handleSubmit(async (v) => {
    setFormError(null);
    setNotVerified(false);
    try {
      const me = await apiPost<Me>("/auth/login", v);
      setMe(me);
      router.push(safeNext(params.get("next"), lang));
    } catch (ex) {
      setFormError(errorMessage(ex, e));
      setNotVerified(ex instanceof ApiError && ex.code === "EMAIL_NOT_VERIFIED");
    }
  });

  return (
    <form onSubmit={onSubmit} noValidate className="space-y-4">
      <FormStatus error={formError} success={params.get("verified") ? t.verify.success : params.get("reset") ? t.reset.success : null} />
      {notVerified && (
        <Link className="text-sm font-medium text-primary underline" href={`/${lang}/verify-email?email=${encodeURIComponent(getValues("email"))}`}>
          {t.login.verifyLink}
        </Link>
      )}
      <FormField id="email" label={t.login.email} error={err.email?.message} required>
        <Input id="email" type="email" autoComplete="username" className={inputClass} aria-invalid={!!err.email}
               aria-describedby={describedBy("email", undefined, err.email?.message)} {...register("email")} />
      </FormField>
      <FormField id="password" label={t.login.password} error={err.password?.message} required>
        <Input id="password" type="password" autoComplete="current-password" className={inputClass} aria-invalid={!!err.password}
               aria-describedby={describedBy("password", undefined, err.password?.message)} {...register("password")} />
      </FormField>
      <Button type="submit" size="lg" className="w-full" disabled={formState.isSubmitting}>{t.login.submit}</Button>
      <div className="flex flex-wrap justify-between gap-2 text-sm">
        <Link className="font-medium text-primary underline" href={`/${lang}/forgot-password`}>{t.login.forgot}</Link>
        <span>
          {t.login.noAccount} <Link className="font-medium text-primary underline" href={`/${lang}/register`}>{t.register.submit}</Link>
        </span>
      </div>
      <p className="rounded-md bg-notice px-3 py-2 text-sm text-notice-foreground">{t.login.demoHint}</p>
    </form>
  );
}

export function ForgotPasswordForm({ lang, t, e }: Props) {
  const router = useRouter();
  const [formError, setFormError] = useState<string | null>(null);
  const schema = z.object({ email: email(e) });
  const { register, handleSubmit, formState } = useForm<z.infer<typeof schema>>({ resolver: zodResolver(schema) });
  const err = formState.errors;
  const onSubmit = handleSubmit(async (v) => {
    setFormError(null);
    try {
      await apiPost("/auth/password-reset/request", v);
      router.push(`/${lang}/reset-password?email=${encodeURIComponent(v.email)}&sent=1`);
    } catch (ex) {
      setFormError(errorMessage(ex, e));
    }
  });
  return (
    <form onSubmit={onSubmit} noValidate className="space-y-4">
      <FormStatus error={formError} />
      <FormField id="email" label={t.login.email} error={err.email?.message} required>
        <Input id="email" type="email" autoComplete="email" className={inputClass} aria-invalid={!!err.email}
               aria-describedby={describedBy("email", undefined, err.email?.message)} {...register("email")} />
      </FormField>
      <Button type="submit" size="lg" className="w-full" disabled={formState.isSubmitting}>{t.forgot.submit}</Button>
    </form>
  );
}

export function ResetPasswordForm({ lang, t, e }: Props) {
  const router = useRouter();
  const params = useSearchParams();
  const [formError, setFormError] = useState<string | null>(null);
  const schema = z
    .object({ email: email(e), code: code(e), newPassword: password(e), confirm: z.string() })
    .refine((v) => v.newPassword === v.confirm, { path: ["confirm"], message: e.passwordMismatch });
  type Values = z.infer<typeof schema>;
  const { register, handleSubmit, setError, formState } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { email: params.get("email") ?? "" },
  });
  const err = formState.errors;
  const onSubmit = handleSubmit(async (v) => {
    setFormError(null);
    try {
      await apiPost("/auth/password-reset/confirm", { email: v.email, code: v.code, newPassword: v.newPassword });
      router.push(`/${lang}/login?reset=1&email=${encodeURIComponent(v.email)}`);
    } catch (ex) {
      if (!applyFieldErrors(ex, setError as never, ["newPassword"])) setFormError(errorMessage(ex, e));
    }
  });
  return (
    <form onSubmit={onSubmit} noValidate className="space-y-4">
      <FormStatus error={formError} success={params.get("sent") ? t.forgot.sent : null} />
      <p className="text-sm text-muted-foreground">{t.verify.demoMail}</p>
      <FormField id="email" label={t.login.email} error={err.email?.message} required>
        <Input id="email" type="email" autoComplete="username" className={inputClass} aria-invalid={!!err.email}
               aria-describedby={describedBy("email", undefined, err.email?.message)} {...register("email")} />
      </FormField>
      <FormField id="code" label={t.reset.code} error={err.code?.message} required>
        <Input id="code" inputMode="numeric" autoComplete="one-time-code" maxLength={6} className={`${inputClass} tracking-[0.4em]`}
               aria-invalid={!!err.code} aria-describedby={describedBy("code", undefined, err.code?.message)} {...register("code")} />
      </FormField>
      <FormField id="newPassword" label={t.reset.newPassword} hint={t.register.passwordHint} error={err.newPassword?.message} required>
        <Input id="newPassword" type="password" autoComplete="new-password" className={inputClass} aria-invalid={!!err.newPassword}
               aria-describedby={describedBy("newPassword", t.register.passwordHint, err.newPassword?.message)} {...register("newPassword")} />
      </FormField>
      <FormField id="confirm" label={t.register.confirmPassword} error={err.confirm?.message} required>
        <Input id="confirm" type="password" autoComplete="new-password" className={inputClass} aria-invalid={!!err.confirm}
               aria-describedby={describedBy("confirm", undefined, err.confirm?.message)} {...register("confirm")} />
      </FormField>
      <Button type="submit" size="lg" className="w-full" disabled={formState.isSubmitting}>{t.reset.submit}</Button>
    </form>
  );
}
