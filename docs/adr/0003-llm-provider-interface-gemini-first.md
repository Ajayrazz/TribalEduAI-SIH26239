# ADR 0003 — Provider-independent LLM interface, Gemini first
**Status:** Accepted (D-030, user decision 2026-11-28). **Date:** 2026-11-28
**Context:** The RAG assistant needs an LLM. The team chose the Google Gemini API initially and wants to be able to switch to Claude, OpenAI or a self-hosted model.
**Decision:** The core RAG logic depends only on `LlmProvider` (`answer(question, passages, locale) → AssistantAnswer` with citations, usage and
abstention). Providers are selected by `LLM_PROVIDER`. Keys are read from server-side environment only. `RetrievalOnlyProvider` is the
always-available fallback, returning cited passages when the LLM is unavailable. `GeminiProvider` is built in Phase 9 with timeouts, retries, rate limiting and token-usage logging.
**Consequences:** Switching providers is a configuration change plus one adapter class. Prompts are centralised and versioned. No credentials ever reach the frontend.
