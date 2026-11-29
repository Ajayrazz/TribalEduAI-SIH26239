package in.tribaleduai.api.identity;

/** Where a role grant applies. Hierarchy for jurisdiction checks: STATE ⊃ DISTRICT ⊃ INSTITUTION. */
public enum ScopeType {
    GLOBAL,
    STATE,
    DISTRICT,
    INSTITUTION,
    SCHEME
}
