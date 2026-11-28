"""Selects the configured LLM provider. Adding a provider = one class implementing LlmProvider + one branch here."""

import logging

from app.config import Settings
from app.llm.base import LlmProvider
from app.llm.retrieval_only import RetrievalOnlyProvider

log = logging.getLogger("tribaleduai.ai.llm")


def build_provider(settings: Settings) -> LlmProvider:
    if settings.llm_provider == "gemini":
        # The Gemini adapter (timeouts, rate limits, token-usage logging) is implemented and tested in Phase 9.
        # Until then, fall back safely instead of failing startup.
        log.warning("LLM_PROVIDER=gemini selected but the Gemini adapter arrives in Phase 9; using retrieval_only")
    return RetrievalOnlyProvider()
