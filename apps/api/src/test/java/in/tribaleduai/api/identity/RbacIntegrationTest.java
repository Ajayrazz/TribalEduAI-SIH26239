package in.tribaleduai.api.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.tribaleduai.api.identity.UserProvisioning.GrantSpec;
import in.tribaleduai.api.support.AuthSupport;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.ObjectMapper;

/** Role- and scope-based access, separation of duties, admin-created officers, session revocation (FR-AUTH-02/04, Conflicts 1–2). */
class RbacIntegrationTest extends AuthSupport {

    @Autowired JdbcClient jdbc;
    @Autowired ObjectMapper json;
    @Autowired JurisdictionPolicy jurisdiction;
    UUID stateId;
    UUID districtId;
    UUID otherDistrictId;
    UUID institutionId;

    @BeforeEach
    void referenceData() {
        String s = UUID.randomUUID().toString().substring(0, 6);
        stateId = jdbc.sql("INSERT INTO states (code, name) VALUES (?, ?) RETURNING id").param("S" + s).param("State " + s).query(UUID.class).single();
        districtId = jdbc.sql("INSERT INTO districts (state_id, code, name) VALUES (?, 'D1', 'District 1') RETURNING id").param(stateId).query(UUID.class).single();
        otherDistrictId = jdbc.sql("INSERT INTO districts (state_id, code, name) VALUES (?, 'D2', 'District 2') RETURNING id").param(stateId).query(UUID.class).single();
        institutionId = jdbc.sql("INSERT INTO institutions (code, name, category, district_id) VALUES (?, 'Inst', 'GOVERNMENT', ?) RETURNING id")
                .param("I" + s).param(districtId).query(UUID.class).single();
    }

    private Cookie sysadmin() throws Exception {
        return loginAsNewUser(new GrantSpec(Role.SYSTEM_ADMIN, ScopeType.GLOBAL, null));
    }

    @Test
    void anonymousIsUnauthenticatedAndApplicantIsForbiddenFromAdminAndAudited() throws Exception {
        getWith("/api/v1/me").andExpect(status().isUnauthorized());
        String email = uniqueEmail("app");
        registerVerified(email);
        Cookie applicant = login(email, PASSWORD);
        getWith("/api/v1/admin/users", applicant).andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
        Integer denied = jdbc.sql("SELECT count(*) FROM audit_events WHERE action = 'ACCESS_DENIED' AND actor_id = (SELECT id FROM users WHERE email_norm = ?)")
                .param(email).query(Integer.class).single();
        assertThat(denied).isGreaterThanOrEqualTo(1);
    }

    @Test
    void adminCreatesScopedOfficerWhoActivatesWithEmailedCode() throws Exception {
        Cookie admin = sysadmin();
        String officer = uniqueEmail("ino");
        postJson("/api/v1/admin/users", """
                {"email":"%s","roles":[{"role":"INSTITUTION_VERIFIER","scopeType":"INSTITUTION","scopeId":"%s"}]}
                """.formatted(officer, institutionId), admin)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING_VERIFICATION"))
                .andExpect(jsonPath("$.data.roles[0].scopeName").value("Inst"));
        assertThat(mail.last(officer).orElseThrow().templateCode()).isEqualTo("ACCOUNT_SETUP_OTP");
        postJson("/api/v1/auth/password-reset/confirm", "{\"email\":\"%s\",\"code\":\"%s\",\"newPassword\":\"Officer-Passphrase-77\"}"
                .formatted(officer, mail.lastCode(officer))).andExpect(status().isOk());
        Cookie s = login(officer, "Officer-Passphrase-77");
        getWith("/api/v1/me", s).andExpect(jsonPath("$.data.roles[0].role").value("INSTITUTION_VERIFIER"))
                .andExpect(jsonPath("$.data.roles[0].scopeType").value("INSTITUTION"));
    }

    @Test
    void grantRulesAreEnforced() throws Exception {
        Cookie admin = sysadmin();
        // role/scope mismatch
        postJson("/api/v1/admin/users", """
                {"email":"%s","roles":[{"role":"INSTITUTION_VERIFIER","scopeType":"GLOBAL"}]}""".formatted(uniqueEmail("x")), admin)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("INVALID_SCOPE_FOR_ROLE"));
        // unknown scope target
        postJson("/api/v1/admin/users", """
                {"email":"%s","roles":[{"role":"DISTRICT_OFFICER","scopeType":"DISTRICT","scopeId":"%s"}]}""".formatted(uniqueEmail("x"), UUID.randomUUID()), admin)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("UNKNOWN_SCOPE"));
        // applicants self-register
        postJson("/api/v1/admin/users", """
                {"email":"%s","roles":[{"role":"APPLICANT","scopeType":"GLOBAL"}]}""".formatted(uniqueEmail("x")), admin)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("APPLICANT_SELF_REGISTERS"));
        // separation of duties within one request
        postJson("/api/v1/admin/users", """
                {"email":"%s","roles":[{"role":"SCHEME_ADMIN","scopeType":"GLOBAL"},{"role":"APPROVING_AUTHORITY","scopeType":"GLOBAL"}]}"""
                .formatted(uniqueEmail("x")), admin)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("SEPARATION_OF_DUTIES"));
        // separation of duties when adding to an existing user
        UUID schemeAdmin = provisioning.createActiveUser(uniqueEmail("sa"), PASSWORD, "en",
                java.util.List.of(new GrantSpec(Role.SCHEME_ADMIN, ScopeType.GLOBAL, null)), false);
        postJson("/api/v1/admin/users/" + schemeAdmin + "/roles", "{\"role\":\"APPROVING_AUTHORITY\",\"scopeType\":\"GLOBAL\"}", admin)
                .andExpect(status().isConflict());
    }

    @Test
    void adminCannotChangeOwnAccess() throws Exception {
        String email = uniqueEmail("self");
        UUID me = provisioning.createActiveUser(email, PASSWORD, "en", java.util.List.of(new GrantSpec(Role.SYSTEM_ADMIN, ScopeType.GLOBAL, null)), false);
        Cookie admin = login(email, PASSWORD);
        postJson("/api/v1/admin/users/" + me + "/disable", "{}", admin)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("SELF_ADMINISTRATION"));
    }

    @Test
    void disablingAUserRevokesSessionsAndBlocksLogin() throws Exception {
        Cookie admin = sysadmin();
        String email = uniqueEmail("dis");
        UUID id = provisioning.createActiveUser(email, PASSWORD, "en", java.util.List.of(new GrantSpec(Role.AUDITOR, ScopeType.GLOBAL, null)), false);
        Cookie victim = login(email, PASSWORD);
        getWith("/api/v1/me", victim).andExpect(status().isOk());
        postJson("/api/v1/admin/users/" + id + "/disable", "{}", admin).andExpect(status().isOk());
        getWith("/api/v1/me", victim).andExpect(status().isUnauthorized());
        postJson("/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("ACCOUNT_DISABLED"));
    }

    @Test
    void roleChangeRevokesTheTargetsSessions() throws Exception {
        Cookie admin = sysadmin();
        String email = uniqueEmail("rc");
        UUID id = provisioning.createActiveUser(email, PASSWORD, "en",
                java.util.List.of(new GrantSpec(Role.DISTRICT_OFFICER, ScopeType.DISTRICT, districtId)), false);
        Cookie s = login(email, PASSWORD);
        postJson("/api/v1/admin/users/" + id + "/roles",
                "{\"role\":\"DISTRICT_OFFICER\",\"scopeType\":\"DISTRICT\",\"scopeId\":\"%s\"}".formatted(otherDistrictId), admin)
                .andExpect(status().isCreated());
        getWith("/api/v1/me", s).andExpect(status().isUnauthorized());
    }

    @Test
    void jurisdictionFollowsStateDistrictInstitutionHierarchy() {
        assertThat(jurisdiction.covers(new RoleGrant(null, Role.INSTITUTION_VERIFIER, ScopeType.INSTITUTION, institutionId), institutionId)).isTrue();
        assertThat(jurisdiction.covers(new RoleGrant(null, Role.DISTRICT_OFFICER, ScopeType.DISTRICT, districtId), institutionId)).isTrue();
        assertThat(jurisdiction.covers(new RoleGrant(null, Role.DISTRICT_OFFICER, ScopeType.DISTRICT, otherDistrictId), institutionId)).isFalse();
        assertThat(jurisdiction.covers(new RoleGrant(null, Role.STATE_OFFICER, ScopeType.STATE, stateId), institutionId)).isTrue();
        assertThat(jurisdiction.covers(new RoleGrant(null, Role.STATE_OFFICER, ScopeType.STATE, UUID.randomUUID()), institutionId)).isFalse();
        assertThat(jurisdiction.covers(new RoleGrant(null, Role.INSTITUTION_VERIFIER, ScopeType.INSTITUTION, institutionId), UUID.randomUUID())).isFalse();
    }
}
