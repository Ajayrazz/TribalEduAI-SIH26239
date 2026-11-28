# Policy sources (official scheme guidelines)
This folder records **where every scheme rule comes from** (D-028, D-029). It is how we satisfy "use official guidelines as the source of truth" without inventing values.

## Process
1. **Collect by hand.** Download the official guideline or notification from the Ministry of Tribal Affairs or the scheme portal (for example
   https://tribal.nic.in/ScholarshiP.aspx, https://dbttribal.gov.in/AllScheme.aspx, the NFST portal). Don't scrape automatically.
2. **Register it.** Add a row to [SOURCE-REGISTER.md](SOURCE-REGISTER.md) with the URL, title, document date, academic year, retrieval date
   and SHA-256 (`shasum -a 256 file.pdf`). Store the PDF in `docs/policy-sources/files/` **only if it is a public government document**.
3. **Transcribe the rules.** For each eligibility condition, document, benefit or deadline, record the value with its page/section and mark it
   `VERIFIED_FROM_SOURCE` or `NEEDS_VERIFICATION`. Never fill a gap with an assumed or previous-year value; leave it `null`.
4. **Review.** A second team member checks every transcribed value against the PDF (Policy Done, R§10.7). Open a **Policy source** issue to track it.
5. **Publish.** The values become a scheme version in the app (Phase 3), labelled **DEMO — transcribed from official source, not
   verified by the policy owner**.

## Pilot schemes
- Post-Matric Scholarship for ST students → [POST-MATRIC-ST.md](POST-MATRIC-ST.md)
- National Fellowship for ST Students (NFST) → [NFST.md](NFST.md)

Source documents and checksums: [SOURCE-REGISTER.md](SOURCE-REGISTER.md), [files/](files/).
