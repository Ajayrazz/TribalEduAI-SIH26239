package in.tribaleduai.api.identity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RoleRulesTest {

    @Test
    void separationOfDutiesMatrix() {
        assertThat(Role.SYSTEM_ADMIN.conflictsWith(Role.SCHEME_ADMIN)).isTrue();
        assertThat(Role.SCHEME_ADMIN.conflictsWith(Role.APPROVING_AUTHORITY)).isTrue();
        assertThat(Role.APPROVING_AUTHORITY.conflictsWith(Role.SELECTION_COMMITTEE_MEMBER)).isTrue();
        assertThat(Role.APPLICANT.conflictsWith(Role.INSTITUTION_VERIFIER)).isTrue();
        assertThat(Role.AUDITOR.conflictsWith(Role.GRIEVANCE_OFFICER)).isTrue();
        assertThat(Role.DISTRICT_OFFICER.conflictsWith(Role.STATE_OFFICER)).isFalse();
        assertThat(Role.SCHEME_ADMIN.conflictsWith(Role.SCHEME_ADMIN)).isFalse();
    }
}
