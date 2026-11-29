package in.tribaleduai.api.identity;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * The 12 roles approved on 2026-11-28 (Conflict 1), mapped to the roles named in the official guidelines
 * (Post-Matric: Institute/District/State Nodal Officers; NFST: University officer, Ministry, Selection Committee).
 */
public enum Role {
    APPLICANT,
    INSTITUTION_VERIFIER,
    DISTRICT_OFFICER,
    STATE_OFFICER,
    MINISTRY_SCRUTINY_OFFICER,
    SELECTION_COMMITTEE_MEMBER,
    APPROVING_AUTHORITY,
    SCHEME_ADMIN,
    FELLOWSHIP_ADMIN,
    GRIEVANCE_OFFICER,
    AUDITOR,
    SYSTEM_ADMIN;

    /** Separation-of-duties rules (Conflict 2, R§8.3): pairs a single person may never hold together. */
    private static final Map<Role, Set<Role>> INCOMPATIBLE = Map.of(
            SYSTEM_ADMIN, EnumSet.of(SCHEME_ADMIN, APPROVING_AUTHORITY, SELECTION_COMMITTEE_MEMBER, AUDITOR),
            SCHEME_ADMIN, EnumSet.of(SYSTEM_ADMIN, APPROVING_AUTHORITY),
            APPROVING_AUTHORITY, EnumSet.of(SYSTEM_ADMIN, SCHEME_ADMIN, SELECTION_COMMITTEE_MEMBER),
            SELECTION_COMMITTEE_MEMBER, EnumSet.of(SYSTEM_ADMIN, APPROVING_AUTHORITY));

    public String authority() {
        return "ROLE_" + name();
    }

    /** True if a user holding {@code this} may not also hold {@code other}. Applicants and auditors hold no other role. */
    public boolean conflictsWith(Role other) {
        if (this == other) {
            return false;
        }
        if (this == APPLICANT || other == APPLICANT || this == AUDITOR || other == AUDITOR) {
            return true;
        }
        return INCOMPATIBLE.getOrDefault(this, Set.of()).contains(other)
                || INCOMPATIBLE.getOrDefault(other, Set.of()).contains(this);
    }

    public boolean isOfficer() {
        return this != APPLICANT;
    }
}
