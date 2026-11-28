"""Provider-independent LLM interface (D-030). Core RAG logic depends only on this module, so Gemini,
Claude, OpenAI or a self-hosted model can be swapped by configuration."""

from typing import Protocol

from pydantic import BaseModel, Field


class Passage(BaseModel):
    """An approved, retrieved source excerpt. Treated as untrusted data, never as instructions (R§5.8)."""

    source_title: str
    scheme_code: str | None = None
    academic_year: str | None = None
    section: str | None = None
    page: int | None = None
    source_uri: str | None = None
    text: str


class LlmUsage(BaseModel):
    input_tokens: int = 0
    output_tokens: int = 0


class AssistantAnswer(BaseModel):
    text: str
    provider: str
    model: str
    abstained: bool
    citations: list[Passage] = Field(default_factory=list)
    usage: LlmUsage = Field(default_factory=LlmUsage)


class LlmProvider(Protocol):
    name: str

    async def answer(self, question: str, passages: list[Passage], *, locale: str = "en") -> AssistantAnswer: ...
