import { expect, type APIRequestContext } from "@playwright/test";

const MAILPIT = process.env.MAILPIT_URL ?? `http://localhost:${process.env.MAILPIT_HOST_PORT ?? "8026"}`;

/** Reads the newest 6-digit code emailed to `to` from Mailpit (local SMTP sink), retrying until it arrives. */
export async function latestCode(request: APIRequestContext, to: string): Promise<string> {
  let code: string | undefined;
  await expect
    .poll(async () => {
      const search = await request.get(`${MAILPIT}/api/v1/search`, { params: { query: `to:"${to}"`, limit: "1" } });
      const messages = (await search.json()).messages ?? [];
      if (!messages.length) return undefined;
      const msg = await (await request.get(`${MAILPIT}/api/v1/message/${messages[0].ID}`)).json();
      code = /\b(\d{6})\b/.exec(msg.Text ?? "")?.[1];
      return code;
    }, { timeout: 15_000 })
    .toBeTruthy();
  return code!;
}
