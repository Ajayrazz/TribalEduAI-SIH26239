"""Fallback provider: returns the retrieved passages verbatim with citations, no generation.
Used when no LLM is configured or the LLM provider is unavailable."""

from app.llm.base import AssistantAnswer, Passage

ABSTAIN = {
    "en": (
        "I could not verify this from the approved scheme documents. "
        "Please check the official guideline or contact the scheme helpdesk."
    ),
    "hi": ("मैं स्वीकृत योजना दस्तावेज़ों से इसकी पुष्टि नहीं कर सका। कृपया आधिकारिक दिशानिर्देश देखें या योजना हेल्पडेस्क से संपर्क करें।"),
}
INTRO = {
    "en": "These passages from approved documents may answer your question:",
    "hi": "स्वीकृत दस्तावेज़ों के ये अंश आपके प्रश्न का उत्तर दे सकते हैं:",
}


def _cite(p: Passage) -> str:
    parts = [p.source_title]
    if p.academic_year:
        parts.append(p.academic_year)
    if p.section:
        parts.append(f"section {p.section}")
    if p.page is not None:
        parts.append(f"page {p.page}")
    return ", ".join(parts)


class RetrievalOnlyProvider:
    name = "retrieval_only"

    async def answer(self, question: str, passages: list[Passage], *, locale: str = "en") -> AssistantAnswer:
        lang = locale if locale in ABSTAIN else "en"
        if not passages:
            return AssistantAnswer(text=ABSTAIN[lang], provider=self.name, model="none", abstained=True)
        body = "\n\n".join(f"[{i}] {p.text.strip()}\n— {_cite(p)}" for i, p in enumerate(passages, start=1))
        return AssistantAnswer(
            text=f"{INTRO[lang]}\n\n{body}",
            provider=self.name,
            model="none",
            abstained=False,
            citations=passages,
        )
