"""Wire contracts shared with the core API. Source of truth: docs/api/ai-service.openapi.yaml.

The document result follows the report's AI output contract (R§5.5). All extracted values are
provisional machine evidence: they never approve, reject or authenticate anything (R§5.1).
"""

from typing import Any, Literal
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field
from pydantic.alias_generators import to_camel


class CamelModel(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True, extra="forbid")


JobType = Literal["PING", "DOCUMENT_PROCESS"]


class JobRequest(CamelModel):
    job_id: UUID
    job_type: JobType
    payload: dict[str, Any] = Field(default_factory=dict)
    callback_url: str = Field(max_length=500)
    correlation_id: str = Field(min_length=8, max_length=64, pattern=r"^[A-Za-z0-9-]+$")


class JobAccepted(CamelModel):
    job_id: UUID
    accepted: bool = True
    duplicate: bool = False


class JobResultCallback(CamelModel):
    result_id: str
    status: Literal["SUCCEEDED", "FAILED"]
    output: dict[str, Any] | None = None
    error: str | None = Field(default=None, max_length=1000)


# ---- R§5.5 document intelligence output ----


class ClassifiedValue(CamelModel):
    value: str
    confidence: float = Field(ge=0.0, le=1.0)


class Evidence(CamelModel):
    page: int = Field(ge=1)
    bbox: list[float] = Field(min_length=4, max_length=4)


class ExtractedField(CamelModel):
    key: str
    raw_text: str | None = None
    normalized_value: Any = None
    confidence: float = Field(ge=0.0, le=1.0)
    evidence: Evidence | None = None


class Flag(CamelModel):
    code: str
    severity: Literal["INFO", "REVIEW"]
    message: str


class DocumentResult(CamelModel):
    job_id: UUID
    document_id: UUID | None = None
    pipeline_version: str
    model_version: str
    document_class: ClassifiedValue
    fields: list[ExtractedField] = Field(default_factory=list)
    flags: list[Flag] = Field(default_factory=list)
    status: Literal["EXTRACTED", "REVIEW_REQUIRED", "FAILED"]
