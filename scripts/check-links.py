#!/usr/bin/env python3
"""Checks that every relative Markdown link (and #anchor within the target file) in the repository's docs resolves.
External http(s) links are not fetched here (government sites are slow/flaky); they are recorded with retrieval dates in the docs."""
import re
import sys
import unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SKIP = {"node_modules", ".git", "target", ".next", "files"}
LINK = re.compile(r"(?<!!)\[[^\]]*\]\(([^)\s]+)(?:\s+\"[^\"]*\")?\)")


def slug(heading: str) -> str:
    h = unicodedata.normalize("NFKD", heading.strip().lower())
    h = re.sub(r"[^\w\- ]", "", h)
    return h.replace(" ", "-")


def anchors(md: Path) -> set[str]:
    out, seen = set(), {}
    in_code = False
    for line in md.read_text(encoding="utf-8").splitlines():
        if line.startswith("```"):
            in_code = not in_code
        if not in_code and (m := re.match(r"#{1,6}\s+(.*)", line)):
            s = slug(re.sub(r"`", "", m.group(1)))
            n = seen.get(s, 0)
            out.add(s if n == 0 else f"{s}-{n}")
            seen[s] = n + 1
    return out


errors, checked = [], 0
for md in sorted(ROOT.rglob("*.md")):
    if any(p in SKIP for p in md.relative_to(ROOT).parts):
        continue
    text = re.sub(r"```.*?```", "", md.read_text(encoding="utf-8"), flags=re.S)
    for target in LINK.findall(text):
        if re.match(r"^[a-z]+:", target) or target.startswith("mailto:"):
            continue
        checked += 1
        path, _, frag = target.partition("#")
        dest = (md.parent / path).resolve() if path else md
        if not dest.exists():
            errors.append(f"{md.relative_to(ROOT)}: missing target {target}")
        elif frag and dest.suffix == ".md" and frag not in anchors(dest):
            errors.append(f"{md.relative_to(ROOT)}: missing anchor #{frag} in {dest.relative_to(ROOT)}")
print("\n".join(errors) or f"OK   {checked} relative links resolve")
sys.exit(1 if errors else 0)
