# 05 — AI implementation
Source: R§5. LLM provider: **Gemini first, behind a swappable interface** (D-030).

## Guardrails (R§5.1)
AI never authenticates documents, decides eligibility, determines merit or issues decisions. Every extracted value is provisional until a person reviews it.
Enforced structurally: the AI service has no database access to application state, and its results arrive only as job output.

## Document pipeline (R§5.2), by phase
| Step | Phase | Status |
|---|---|---|
| Quarantine, signature/MIME/size checks, ClamAV | 4 | ⏳ (ClamAV container ready) |
| Preprocess (PyMuPDF, Pillow, OpenCV: deskew, denoise) | 5 | ⏳ |
| Classify (rules + lightweight classifier) | 5 | ⏳ |
| OCR (PaddleOCR; Tesseract fallback) | 5 | ⏳ |
| Extract and normalise (deterministic parsers) | 5 | ⏳ |
| Calibrated per-field confidence, consistency checks, flags | 5 | ⏳ |
| Result contract plus async delivery | 1 | ✅ stub that always returns REVIEW_REQUIRED |

## Output contract (R§5.5)
Defined in `apps/ai-service/app/contracts.py` (`DocumentResult`) and published in `docs/api/ai-service.openapi.json`:
`jobId, documentId, pipelineVersion, modelVersion, documentClass{value,confidence}, fields[{key, rawText, normalizedValue, confidence,
evidence{page,bbox}}], flags[{code, severity INFO|REVIEW, message}], status EXTRACTED|REVIEW_REQUIRED|FAILED`.

## Confidence and review policy (R§5.6)
Thresholds are calibrated per document type, language and field; there is no global threshold. Low confidence, missing fields, mismatches or unsupported
languages create a review task. Officer corrections are stored separately. Applicant documents are never used for training.

## RAG assistant (R§5.7–5.8)
- Corpus: only **approved** guideline documents (knowledge module, Phase 9), chunked by section, embedded with a self-hosted multilingual
  model (D-018), and stored in pgvector with scheme, year and language metadata.
- `LlmProvider` protocol (`app/llm/base.py`) → `RetrievalOnlyProvider` (✅ fallback that returns cited passages, abstains with no evidence, EN/HI) and
  `GeminiProvider` (⏳ Phase 9: timeouts, retries, rate limit, token-usage logging, PII redaction). Selected with `LLM_PROVIDER`;
  the key is read only from `GEMINI_API_KEY` on the server side. `GEMINI_MODEL` must be set explicitly, and no default model is assumed.
- Prompts are centralised in `app/prompts/` and versioned by content hash (`load_prompt`). The system prompt follows R§5.8.
- If Gemini is unavailable, the assistant falls back to retrieval-only output: passages and citations, no generated text.

## Evaluation plan (R§5.9)
Classification macro-F1 · OCR exact/normalised match ≥ 90% (weaker fields disclosed) · calibration ECE · anomaly-flag precision ·
RAG citation validity ≥ 95% · prompt-injection, leakage and cross-scheme retrieval tests. Reports go in `docs/ai-eval/`.

## Operational controls (R§5.10)
Idempotent job IDs, retries and DLQ (✅) · model, prompt and corpus versions recorded · PII redaction in logs · model card and rollback ·
manual processing path when the AI service is down (the job is re-queued, and officers can always review manually).
