# Use-case diagrams

> Mermaid has no native UML use-case notation. These diagrams use a flowchart: **actors** are rounded nodes outside the system boundary, and **use cases** are
> stadium-shaped nodes inside the `TribalEduAI` subgraph. Use-case IDs match the SRS §7 (UC-01…UC-12). Status: **DESIGN**. Actor names are pending approval of Conflicts 1–2.

## 1. Applicant and assistant
```mermaid
flowchart LR
    A(["Applicant / student"])
    subgraph SYS["TribalEduAI"]
        UC01(["UC-01 Register & verify email (OTP)"])
        UC02(["UC-02 Discover scheme & preliminary eligibility"])
        UC03(["UC-03 Apply with documents"])
        UC05(["UC-05 Respond to deficiency"])
        UC10(["UC-10 Raise grievance"])
        UC11(["UC-11 Ask assistant (cited answers)"])
        TRK(["Track status & timeline"])
        FEL(["Submit fellowship joining / progress"])
    end
    A --- UC01
    A --- UC02
    A --- UC03
    A --- UC05
    A --- UC10
    A --- UC11
    A --- TRK
    A --- FEL
    UC03 -. "include" .-> OCR(["Machine extraction (OCR)"])
    UC03 -. "include" .-> ELG(["Official eligibility evaluation"])
    OCR --- AIS(["AI service"])
    UC11 --- AIS
```

## 2. Officers, committee and administration
```mermaid
flowchart LR
    INO(["Institute / University officer"])
    DIS(["District officer"])
    STA(["State officer"])
    MIN(["Ministry scrutiny officer"])
    COM(["Selection committee"])
    APR(["Approving authority"])
    ADM(["Scheme administrator"])
    FAD(["Fellowship administrator"])
    GRO(["Grievance officer"])
    AUD(["Auditor"])
    subgraph SYS["TribalEduAI"]
        UC04(["UC-04 Verify application: verify / defective / reject"])
        UC12(["UC-12 Review integrity flag"])
        UC06(["UC-06 Committee assessment"])
        UC07(["UC-07 Record official decision"])
        UC08(["UC-08 Publish scheme version (dual approval)"])
        UC09(["UC-09 Fellowship continuation"])
        GRV(["Resolve grievance"])
        DSH(["Dashboards & reports"])
        AUDL(["Inspect audit trail"])
    end
    INO --- UC04
    DIS --- UC04
    STA --- UC04
    MIN --- UC04
    INO --- UC12
    MIN --- UC12
    COM --- UC06
    APR --- UC07
    ADM --- UC08
    ADM --- DSH
    FAD --- UC09
    INO --- UC09
    GRO --- GRV
    AUD --- AUDL
    UC07 -. "requires" .-> UC06
```
