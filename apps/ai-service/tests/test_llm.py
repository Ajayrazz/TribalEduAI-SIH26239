import asyncio

from app.config import Settings
from app.llm.base import Passage
from app.llm.factory import build_provider
from app.llm.retrieval_only import RetrievalOnlyProvider
from app.prompts import load_prompt


def test_retrieval_only_abstains_without_evidence():
    ans = asyncio.run(RetrievalOnlyProvider().answer("What is the income limit?", []))
    assert ans.abstained is True
    assert ans.citations == []
    assert "could not verify" in ans.text


def test_retrieval_only_returns_cited_passages_in_hindi():
    p = Passage(source_title="DEMO guideline", academic_year="2026-27", section="4.1", page=3, text="Sample text.")
    ans = asyncio.run(RetrievalOnlyProvider().answer("प्रश्न", [p], locale="hi"))
    assert ans.abstained is False
    assert ans.citations == [p]
    assert "DEMO guideline, 2026-27, section 4.1, page 3" in ans.text


def test_gemini_selection_falls_back_safely_until_adapter_exists():
    provider = build_provider(Settings(llm_provider="gemini"))
    assert provider.name == "retrieval_only"


def test_system_prompt_forbids_decisions_and_is_versioned():
    text, version = load_prompt("assistant_system")
    assert "Never decide an applicant's eligibility" in text
    assert len(version) == 12
