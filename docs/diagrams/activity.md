# Activity diagrams

## 1. Application lifecycle with configurable scrutiny stages — DESIGN
Stage lists come from scheme configuration (PMS: institute → district → state; NFST: university → ministry; SRC-001 §5, SRC-002 §3.4).
Whether stage officers may reject depends on **Conflict 6** (pending).
```mermaid
flowchart TD
    start([Start]) --> draft[Fill draft and upload documents]
    draft --> submit{Submit?}
    submit -- no --> draft
    submit -- yes --> snap[Snapshot + pin scheme version]
    snap --> elig[Official eligibility evaluation]
    elig --> stage[Next configured scrutiny stage]
    stage --> review[Officer reviews documents, flags and eligibility trace]
    review --> act{Officer action}
    act -- defective --> def[Deficiency: reason + due date]
    def --> resp{Applicant responds before due date?}
    resp -- yes --> stage
    resp -- no --> esc[Escalate to officer — no auto-rejection]
    esc --> review
    act -- reject --> rej["Rejected with reason (C6)"]
    act -- verify --> more{More stages?}
    more -- yes --> stage
    more -- no --> sel[Ready for selection]
    sel --> comm[Committee assessment]
    comm --> dec{Approving authority decision}
    dec -- approve --> appr[Approved]
    dec -- waitlist --> wl[Waitlisted]
    dec -- reject --> rej
    appr --> award[Award / fellowship lifecycle]
    award --> done([End])
    rej --> done
    wl --> done
```

## 2. Eligibility rule evaluation (three-valued) — DESIGN (Phase 6)
```mermaid
flowchart TD
    s([For each rule in rule-ID order]) --> ev[Evaluate expression over typed facts]
    ev --> v{Result}
    v -- UNKNOWN --> nr1[Rule = onUnknown, default NEEDS_REVIEW]
    v -- TRUE --> pass[Rule = PASS]
    v -- FALSE --> ver{Rule verification status}
    ver -- NEEDS_VERIFICATION --> nr2["Rule = NEEDS_REVIEW (not verified against official source)"]
    ver -- VERIFIED_FROM_SOURCE --> mand{Mandatory?}
    mand -- yes --> fail[Rule = FAIL]
    mand -- no --> pass
    nr1 --> agg
    nr2 --> agg
    pass --> agg
    fail --> agg
    agg{All rules done?} -- no --> s
    agg -- yes --> o{Any FAIL?}
    o -- yes --> OF[Overall FAIL → authorised review, never auto-reject]
    o -- no --> o2{Any NEEDS_REVIEW?}
    o2 -- yes --> ON[Overall NEEDS_REVIEW]
    o2 -- no --> OP[Overall PASS — not an award]
```
