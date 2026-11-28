"""Centralised, versioned prompt templates (R§5.10: record prompt versions for reproducibility)."""

import hashlib
from functools import lru_cache
from pathlib import Path

_DIR = Path(__file__).parent


@lru_cache
def load_prompt(name: str) -> tuple[str, str]:
    """Returns (template, version) where version is a short content hash logged with every LLM call."""
    text = (_DIR / f"{name}.md").read_text(encoding="utf-8")
    return text, hashlib.sha256(text.encode()).hexdigest()[:12]
