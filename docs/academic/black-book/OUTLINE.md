# Project Report (Black Book): structure and source map

**Status: OUTLINE ONLY.** Chapters are written when their evidence exists. Every figure, table, metric and screenshot must come from the repository or from actual test runs.
The final document is converted from Markdown to DOCX or PDF using the official LPU capstone template once received. Until then the formatting is provisional.

## Confirmed details
| Field | Value |
|---|---|
| University | Lovely Professional University (LPU) |
| Degree / programme | B.Tech, Computer Science and Engineering |
| Project title | TribalEduAI – AI-Enabled Scholarship and Fellowship Management System for Scheduled Tribes |
| Problem statement | Smart India Hackathon 2026, SIH26239 (Ministry of Tribal Affairs) |

## Placeholders (do not fill until confirmed by the team)
`[FACULTY GUIDE NAME]` · `[GUIDE DESIGNATION / DEPARTMENT]` · `[TEAM MEMBER NAMES AND REGISTRATION NUMBERS]` · `[SECTION / GROUP]` · `[ACADEMIC SESSION]` ·
`[SUBMISSION DATE]` · `[LPU CERTIFICATE FORMAT]` · `[DECLARATION FORMAT]` · `[DEPARTMENT FORMATTING RULES: font, margins, citation style, page limits]`.
No signatures, certificates or names will be generated.

## Chapter map (33 required sections → repository evidence)
| # | Section | Primary source in repo | Ready? |
|---|---|---|---|
| 1 | Title page | this file (confirmed fields + placeholders) | template pending |
| 2 | Certificate | LPU format | ⛔ awaiting format |
| 3 | Declaration | LPU format | ⛔ awaiting format |
| 4 | Acknowledgement | team to write | ⛔ |
| 5 | Abstract | written last, from results | ☐ |
| 6 | Table of contents | generated | ☐ |
| 7 | Introduction | MENTOR-PROGRESS-REPORT §1, PROJECT-CONTEXT §2 | ◐ |
| 8 | Problem statement | docs/academic/01-portal-study §1 (verified SIH26239 text) | ✔ source ready |
| 9 | Objectives | 04-SRS §2.2 | ✔ |
| 10 | Literature review | 02-literature-review (verified references) | ◐ (expand) |
| 11 | Existing system analysis | 01-portal-study §3–5 | ✔ |
| 12 | Proposed system | MASTER-PLAN, SYSTEM-ARCHITECTURE | ◐ |
| 13 | Requirement analysis | 03-stakeholder-requirements | ✔ draft |
| 14 | SRS | 04-SRS | ✔ draft |
| 15 | Feasibility study | to write: technical (stack proven in Phase 1), operational, economic (no paid infrastructure yet), legal (DPDP, Aadhaar constraints) | ☐ |
| 16 | System architecture | docs/diagrams/component.md, SYSTEM-ARCHITECTURE | ✔ |
| 17 | Technology stack | TECHNICAL-DECISIONS | ✔ |
| 18 | Database design | DATABASE-DESIGN, diagrams/er-* | ◐ |
| 19 | ER diagram | diagrams/er-current.md (generated) + er-planned.md | ◐ |
| 20 | DFD diagrams | diagrams/dfd.md | ✔ draft |
| 21 | Use-case diagrams | diagrams/use-case.md | ✔ draft |
| 22 | Module descriptions | per-phase docs as modules are built | ☐ |
| 23 | Implementation details | code + CHANGELOG | ◐ (foundation) |
| 24 | AI/ML implementation | AI-IMPLEMENTATION + evaluation reports (Phase 5/9) | ☐ |
| 25 | OCR implementation | Phase 5 | ☐ |
| 26 | Eligibility engine | ELIGIBILITY-ENGINE + policy-sources | ◐ design |
| 27 | Security implementation | SECURITY-AND-PRIVACY + tests | ◐ |
| 28 | Testing methodology | TESTING-AND-DEFECT-REGISTER | ◐ |
| 29 | Results and screenshots | real screenshots from the running app only | ☐ |
| 30 | Limitations | tracker "pending"; honest gaps in 01/02 | ◐ |
| 31 | Future scope | roadmap | ◐ |
| 32 | Conclusion | last | ☐ |
| 33 | References | 02-literature-review references (verified) + policy SRC-xxx | ◐ |

## Conversion plan
Pandoc (Markdown → DOCX with the LPU reference template). Mermaid diagrams are pre-rendered to PNG/SVG with mermaid-cli for the report.
