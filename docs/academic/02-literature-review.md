# 02 — Literature review, existing system analysis and gap analysis

**Capstone activity:** CAP-02 · **Prepared:** 2026-11-28.
**Reference policy:** a reference is listed only after its bibliographic record was checked online on 2026-11-28, through the publisher, arXiv, an official government site or
an established bibliographic index. News sources are used only for factual events and are marked as news. The reference list is deliberately small. Further sources
should be added through the same verification step. **No findings are invented.** Where the literature is silent, this document says so.

## 1. Scholarship management systems and digital public service delivery
India's scholarship ecosystem is portal-based. NSP, run under MeitY, provides one-time registration, institute and officer logins, Aadhaar-seeding checks and payment tracking
[R1]. MoTA's schemes are split between State-run Post-Matric/Pre-Matric portals that feed the DBT Tribal MIS [R2], and MoTA-run portals for NFST and NOS [R3][R4] (see 01-portal-study).
Academic study of these platforms is sparse. A 2024 paper by Samu et al. lists challenges of the national portal, including "non-automated systems, complex application processes,
reliance on physical verifications, and delays in scholarship disbursement", and proposes blockchain-based disbursement [R5]. It does not report measured delays.
**Gap G1:** we found no peer-reviewed measurement of verification or processing time for ST scholarship portals. Our design therefore uses observable proxies (published notices, R3)
and instruments its own processing-time metrics.

## 2. Rule-based eligibility vs predictive models
Explainability is a prerequisite for accountable public-sector algorithms. The problem statement itself requires "human oversight" [R6], and Indian data-protection law now
regulates processing of personal data [R7]. Predictive or learned eligibility models are hard to audit, and the report this project follows explicitly rules out opaque scoring (R§1.4).
Deterministic rules, kept as versioned configuration and evaluated with three-valued logic (true, false, unknown), make every outcome reproducible and attributable to a cited
guideline clause. That is the approach taken in TribalEduAI (docs/ELIGIBILITY-ENGINE.md). **Gap G2:** existing portals record verification decisions as free-text remarks
(SRC-001 §5.1(d)). None exposes a machine-checkable rule trace to applicants or officers.

## 3. OCR and document intelligence
Tesseract is a long-standing open-source OCR engine; its architecture (line finding, features/classification, adaptive classifier) is described by Smith [R8]. PP-OCR (PaddleOCR) is a
lightweight pipeline with text detection (Differentiable Binarization), box rectification and CRNN recognition, reported to be about 3.5 MB for 6,622 Chinese characters, with multilingual models [R9].
Layout-aware models such as LayoutLM jointly pre-train on text and 2-D layout and improve form and receipt understanding [R10]. These results come from standard benchmarks.
**Gap G3:** we found no published benchmark of these engines on Indian government certificates (ST, income, caste) with stamps, handwriting and bilingual text. TribalEduAI will build a
small, synthetic, labelled evaluation set and report field-level accuracy honestly (R§5.9). It will not borrow benchmark numbers.

## 4. Fraud and duplicate application detection
Record linkage, which means deciding whether two records describe the same entity, was formalised probabilistically by Fellegi and Sunter [R11]. Christen's monograph covers practical
blocking, comparison and classification for duplicate detection [R12]. Anomaly-detection methods are surveyed by Chandola, Banerjee and Kumar, who note that each technique's
assumptions about "normal" behaviour determine where it applies [R13]. The need is real in this domain: the Himachal Pradesh scholarship case, investigated by the CBI from 2019,
involved scholarships for SC/ST/OBC students not reaching eligible students, and charge sheets against institutions and individuals [R14, news]. The Post-Matric guideline requires States to
keep beneficiary databases "to ensure de-duplication" (SRC-001 §6.2). **Gap G4:** the portals described publicly do not expose explainable duplicate or anomaly flags to verifying officers.
TribalEduAI starts with deterministic checks (document hash reuse, duplicate submissions, certificate-number collisions) and adds statistical flags only with evidence. Every flag
goes to human review (team decision, 2026-11-28).

## 5. AI assistance and RAG for government information
Retrieval-augmented generation (RAG) combines a retriever with a generator so answers are conditioned on retrieved documents [R15]. A recent survey describes the progression
from naive to modular RAG and its evaluation [R16]. LLMs hallucinate, meaning they produce fluent but unsupported content [R17], which is unacceptable for eligibility guidance. NSP already
offers a scripted virtual assistant ("VANI") [R1]. **Gap G5:** no portal we studied offers answers grounded in the current scheme guidelines with citations and explicit abstention.
TribalEduAI's assistant answers only from approved documents, cites the document, section and year, and abstains otherwise (R§5.8). It is built behind a provider-independent interface, with Gemini first.

## 6. Multilingual accessibility
Indian government websites and apps are expected to follow GIGW 3.0 (2023), which aligns with WCAG 2.1 Level AA [R18][R19]. NSP provides an accessibility toolbar and several
languages [R1]. **Gap G6:** tribal-language support is absent from the portals studied. TribalEduAI ships English and Hindi with an extensible i18n architecture. It does **not** claim tribal-language
support until real translations exist (team decision).

## 7. Comparison matrix
Capabilities are as observed on public pages and guidelines (see 01-portal-study). "—" means not observed. It does not mean confirmed absent.
| Capability | NSP | State PMS portals (via DBT Tribal) | NFST portal | NOS portal | **TribalEduAI (target)** |
|---|---|---|---|---|---|
| Multi-scheme single platform | ✔ (many ministries) | per State | NFST only | NOS only | ✔ configurable schemes |
| One-time registration | ✔ OTR | — | — | — | ✔ (profile reused across schemes) |
| Scheme rules as versioned configuration | — | — | — | — | ✔ |
| Per-rule eligibility explanation | — | — | — | — | ✔ (PASS/FAIL/NEEDS_REVIEW) |
| Multi-level verification | ✔ institute/district/state | ✔ | ✔ university → Ministry | — | ✔ configurable stages |
| Defect / resubmission loop | ✔ | ✔ | ✔ | — | ✔ with history |
| DigiLocker | (Aadhaar-linked) | optional | ✔ | ✔ | adapter only (not authorised) |
| OCR-assisted document review | — | — | — | — | ✔ (assistive) |
| Duplicate / anomaly flags to officers | — | State de-dup database | — | — | ✔ (human review) |
| Transparent merit computation | — | — | merit list published; formula in notice | — | ✔ formula + inputs + version |
| Grounded AI assistant with citations | scripted assistant | — | — | — | ✔ |
| Dashboards | ✔ public | ✔ MIS | ✔ | ✔ | ✔ role-scoped |
| SMS/email alerts | — (helpdesks) | ✔ (DBT to States) | — | ✔ | ✔ email; SMS stub |
| Accessibility / languages | ✔ toolbar, many languages | — | — | — | ✔ WCAG checks; EN/HI |

## 8. Summary of gaps and how TribalEduAI addresses them
| Gap | Response | Status |
|---|---|---|
| G1 No measured processing times | Instrument stage ageing and SLA metrics | Planned (Phase 7, 10) |
| G2 No machine-checkable rule trace | Versioned DSL with cited rules and replay | Planned (Phase 6) |
| G3 No OCR benchmark for Indian certificates | Synthetic labelled set; field-level metrics | Planned (Phase 5) |
| G4 No explainable duplicate flags | Integrity module with human review | Planned (Phase 5b) |
| G5 No grounded assistant | RAG with citations and abstention | Interface + fallback done; RAG Phase 9 |
| G6 No tribal-language support | i18n architecture; EN/HI now | Partial |

## References (verified 2026-11-28)
- [R1] National Scholarship Portal, MeitY. https://scholarships.gov.in/ (public pages retrieved 2026-11-28).
- [R2] Ministry of Tribal Affairs, DBT Tribal: All Schemes. https://dbttribal.gov.in/AllScheme.aspx (retrieved 2026-11-28).
- [R3] Ministry of Tribal Affairs, National Tribal Fellowship Portal. https://fellowship.tribal.gov.in/ (retrieved 2026-11-28); guidelines SRC-002…SRC-006 in docs/policy-sources.
- [R4] Ministry of Tribal Affairs, National Overseas Scholarship Portal. https://overseas.tribal.gov.in/ (retrieved 2026-11-28).
- [R5] Samu et al. (2024). "Blockchain based intelligent disbursement in National Scholarship Portal." *IET Blockchain*. https://doi.org/10.1049/blc2.12092
- [R6] Smart India Hackathon 2026, Problem Statement SIH26239. https://sih.gov.in/sih2026PS (retrieved 2026-11-28).
- [R7] The Digital Personal Data Protection Act, 2023 (Act No. 22 of 2023). India Code: https://www.indiacode.nic.in/bitstream/123456789/22037/2/a2023-22.pdf
- [R8] R. Smith (2007). "An Overview of the Tesseract OCR Engine." *Proc. ICDAR 2007*, IEEE, pp. 629–633. https://doi.org/10.1109/ICDAR.2007.56
- [R9] Y. Du et al. (2020). "PP-OCR: A Practical Ultra Lightweight OCR System." arXiv:2009.09941. https://arxiv.org/abs/2009.09941
- [R10] Y. Xu, M. Li, L. Cui, S. Huang, F. Wei, M. Zhou (2020). "LayoutLM: Pre-training of Text and Layout for Document Image Understanding." *KDD '20*. https://doi.org/10.1145/3394486.3403172
- [R11] I. P. Fellegi, A. B. Sunter (1969). "A Theory for Record Linkage." *JASA* 64(328), 1183–1210. https://doi.org/10.2307/2286061
- [R12] P. Christen (2012). *Data Matching: Concepts and Techniques for Record Linkage, Entity Resolution, and Duplicate Detection.* Springer. https://doi.org/10.1007/978-3-642-31164-2
- [R13] V. Chandola, A. Banerjee, V. Kumar (2009). "Anomaly Detection: A Survey." *ACM Computing Surveys* 41(3), Art. 15. https://doi.org/10.1145/1541880.1541882
- [R14] *News.* "Himachal multi-crore scholarship scam: CBI files charge sheet against 20 institutes, 105 persons." Deccan Herald / The Tribune. https://www.tribuneindia.com/news/himachal/cbi-files-chargesheet-against-20-institutions-105-individuals-605390
- [R15] P. Lewis et al. (2020). "Retrieval-Augmented Generation for Knowledge-Intensive NLP Tasks." *NeurIPS 33*. https://arxiv.org/abs/2005.11401
- [R16] Y. Gao et al. (2023). "Retrieval-Augmented Generation for Large Language Models: A Survey." arXiv:2312.10997. https://arxiv.org/abs/2312.10997
- [R17] Z. Ji et al. (2023). "Survey of Hallucination in Natural Language Generation." *ACM Computing Surveys* 55(12). https://doi.org/10.1145/3571730
- [R18] Guidelines for Indian Government Websites and Apps (GIGW 3.0), MeitY / NIC. https://guidelines.india.gov.in/
- [R19] W3C (2018). Web Content Accessibility Guidelines (WCAG) 2.1, W3C Recommendation. https://www.w3.org/TR/WCAG21/
