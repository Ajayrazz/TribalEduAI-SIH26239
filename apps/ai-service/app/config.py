"""Centralised, environment-driven settings for the AI service (single source for provider/model config)."""

from functools import lru_cache
from typing import Literal

from pydantic import Field, SecretStr
from pydantic_settings import BaseSettings, SettingsConfigDict

PIPELINE_VERSION = "doc-pipeline-0.1-stub"
SERVICE_NAME = "tribaleduai-ai"


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=None, extra="ignore", case_sensitive=False)

    app_env: str = "local"
    log_level: str = "INFO"

    # --- service-to-service auth (D-024) ---
    # Token the API must present to call this service (API -> AI).
    ai_service_token: SecretStr = SecretStr("local_dev_ai_token_change_me")
    # Token this service presents on result callbacks (AI -> API).
    api_internal_token: SecretStr = SecretStr("local_dev_internal_token_change_me")
    # Callbacks are only ever sent to this base URL (prevents SSRF via a forged callbackUrl).
    api_callback_base_url: str = "http://localhost:8080"

    callback_timeout_seconds: float = 10.0
    callback_max_attempts: int = Field(default=3, ge=1, le=10)

    # --- LLM provider (D-030: Gemini first, swappable) ---
    llm_provider: Literal["retrieval_only", "gemini"] = "retrieval_only"
    gemini_api_key: SecretStr | None = None
    # Set GEMINI_MODEL explicitly when the Gemini adapter is enabled (Phase 9); no default model is assumed.
    gemini_model: str = ""
    llm_timeout_seconds: float = 20.0
    llm_max_output_tokens: int = 1024
    llm_temperature: float = 0.1


@lru_cache
def get_settings() -> Settings:
    return Settings()
