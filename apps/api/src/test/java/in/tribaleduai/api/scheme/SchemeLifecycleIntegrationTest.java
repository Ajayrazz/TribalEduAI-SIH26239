package in.tribaleduai.api.scheme;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.tribaleduai.api.identity.Role;
import in.tribaleduai.api.identity.ScopeType;
import in.tribaleduai.api.identity.UserProvisioning.GrantSpec;
import in.tribaleduai.api.support.AuthSupport;
import jakarta.servlet.http.Cookie;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Scheme configuration lifecycle over the real API (FR-SCH-01/02/03, D-028, D-049): DRAFT → IN_REVIEW → PUBLISHED → RETIRED,
 * dual approval, acknowledgement of NEEDS_VERIFICATION items, immutability (API and database trigger), public catalogue, RBAC, audit.
 */
class SchemeLifecycleIntegrationTest extends AuthSupport {

    @Autowired JdbcClient jdbc;
    @Autowired ObjectMapper json;
    @Autowired SchemeProvisioning provisioningApi;

    Cookie author;
    Cookie reviewer;
    UUID authorId;

    @BeforeEach
    void admins() throws Exception {
        String a = uniqueEmail("sa1");
        authorId = provisioning.createActiveUser(a, PASSWORD, "en", List.of(new GrantSpec(Role.SCHEME_ADMIN, ScopeType.GLOBAL, null)), false);
        author = login(a, PASSWORD);
        reviewer = loginAsNewUser(new GrantSpec(Role.SCHEME_ADMIN, ScopeType.GLOBAL, null));
    }

    // ---------------- helpers ----------------

    @SuppressWarnings("unchecked")
    private Map<String, Object> seed() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/demo/schemes/post-matric-st.json")) {
            return json.readValue(in, Map.class);
        }
    }

    private static String code() {
        return "T-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private JsonNode body(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString()).get("data");
    }

    private ResultActions putJson(String path, String content, Cookie session) throws Exception {
        return mvc.perform(put(path).with(csrf()).with(ip(randomIp())).contentType(MediaType.APPLICATION_JSON).content(content).cookie(session));
    }

    /** Creates a scheme with a DRAFT 2026-27 version filled with the seed content; returns {schemeId, versionId}. */
    @SuppressWarnings("unchecked")
    private UUID[] draft(String code, Cookie as) throws Exception {
        Map<String, Object> doc = seed();
        Map<String, Object> s = (Map<String, Object>) doc.get("scheme");
        s.put("code", code);
        s.put("nameEn", "E2E test scheme " + code + " (DEMO)");
        UUID schemeId = UUID.fromString(body(postJson("/api/v1/admin/schemes", json.writeValueAsString(s), as)
                .andExpect(status().isCreated())).get("id").asString());
        JsonNode v = body(postJson("/api/v1/admin/schemes/" + schemeId + "/versions", "{\"academicYear\":\"2026-27\"}", as)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("DRAFT")));
        UUID versionId = UUID.fromString(v.get("id").asString());
        Map<String, Object> content = (Map<String, Object>) doc.get("version");
        content.remove("academicYear");
        content.put("rowVersion", v.get("rowVersion").asLong());
        putJson("/api/v1/admin/scheme-versions/" + versionId, json.writeValueAsString(content), as).andExpect(status().isOk());
        return new UUID[] {schemeId, versionId};
    }

    private UUID published(String code) throws Exception {
        UUID v = draft(code, author)[1];
        postJson("/api/v1/admin/scheme-versions/" + v + "/submit", "{}", author).andExpect(status().isOk());
        postJson("/api/v1/admin/scheme-versions/" + v + "/approve", "{\"acknowledgeUnverifiedRules\":true}", reviewer).andExpect(status().isOk());
        return v;
    }

    // ---------------- tests ----------------

    @Test
    void dualApprovalPublishesAndTheCatalogueShowsOnlyPublishedVersions() throws Exception {
        String code = code();
        UUID v = draft(code, author)[1];
        getWith("/api/v1/schemes/" + code).andExpect(status().isNotFound());

        postJson("/api/v1/admin/scheme-versions/" + v + "/submit", "{}", author)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("IN_REVIEW"))
                .andExpect(jsonPath("$.data.rulesHash").isString());
        // The author cannot approve their own version.
        postJson("/api/v1/admin/scheme-versions/" + v + "/approve", "{\"acknowledgeUnverifiedRules\":true}", author)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("SECOND_PERSON_REQUIRED"));
        // NEEDS_VERIFICATION items must be acknowledged explicitly.
        postJson("/api/v1/admin/scheme-versions/" + v + "/approve", "{}", reviewer)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("UNVERIFIED_RULES_NOT_ACKNOWLEDGED"));
        postJson("/api/v1/admin/scheme-versions/" + v + "/approve", "{\"notes\":\"Checked against SRC-001\",\"acknowledgeUnverifiedRules\":true}", reviewer)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.contentHash").isString())
                .andExpect(jsonPath("$.data.reviews.length()").value(3)); // CREATED, SUBMITTED, PUBLISHED

        JsonNode list = body(getWith("/api/v1/schemes?year=2026-27").andExpect(status().isOk()));
        assertThat(list.valueStream().map(i -> i.get("schemeCode").asString())).contains(code);
        getWith("/api/v1/schemes/" + code).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.item.demo").value(true))
                .andExpect(jsonPath("$.data.item.unverifiedRules").value(1))
                .andExpect(jsonPath("$.data.item.criteria.length()").value(9))
                .andExpect(jsonPath("$.data.item.criteria[6].verification").value("NEEDS_VERIFICATION"))
                .andExpect(jsonPath("$.data.item.benefit.label_en").value("Fees"))
                .andExpect(jsonPath("$.data.sourceChecksum").value("0a198cda53699cce97f72c59608f63a5d282cee33e591ebb57b4d04b6efedc83"))
                .andExpect(jsonPath("$.data.rules.rules[6].verification").value("NEEDS_VERIFICATION"));

        Integer audited = jdbc.sql("SELECT count(*) FROM audit_events WHERE resource_id = ? AND action IN ('SCHEME_VERSION_SUBMITTED','SCHEME_VERSION_PUBLISHED')")
                .param(v.toString()).query(Integer.class).single();
        assertThat(audited).isEqualTo(2);
    }

    @Test
    void reviewerCanReturnADraftWithNotesAndTheAuthorCannot() throws Exception {
        UUID v = draft(code(), author)[1];
        postJson("/api/v1/admin/scheme-versions/" + v + "/submit", "{}", author).andExpect(status().isOk());
        postJson("/api/v1/admin/scheme-versions/" + v + "/return", "{\"notes\":\"x\"}", author)
                .andExpect(jsonPath("$.error.code").value("SECOND_PERSON_REQUIRED"));
        postJson("/api/v1/admin/scheme-versions/" + v + "/return", "{}", reviewer)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("NOTES_REQUIRED"));
        postJson("/api/v1/admin/scheme-versions/" + v + "/return", "{\"notes\":\"Stipend for Group II differs on p.7\"}", reviewer)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("DRAFT"));
    }

    @Test
    void invalidContentIsRejectedWithJsonPaths() throws Exception {
        UUID v = draft(code(), author)[1];
        String bad = """
                {"rowVersion": %d, "config": {}, "formSchema": {"sections": []}, "documentRequirements": [], "workflowStages": [],
                 "rules": {"dslVersion": "1.0", "params": {}, "rules": [{"id": "X-R01", "label_en": "a", "label_hi": "b", "severity": "MANDATORY",
                   "onUnknown": "FAIL", "verification": "VERIFIED_FROM_SOURCE", "source": {"ref": "SRC-001", "page": "1"},
                   "expression": {"op": "EVAL", "code": "rm"}}]}}"""
                .formatted(body(getWith("/api/v1/admin/scheme-versions/" + v, author)).get("rowVersion").asLong());
        putJson("/api/v1/admin/scheme-versions/" + v, bad, author)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("SCHEME_CONTENT_INVALID"))
                .andExpect(jsonPath("$.error.fieldErrors[?(@.field == 'rules.rules[0].onUnknown')]").isNotEmpty())
                .andExpect(jsonPath("$.error.fieldErrors[?(@.field == 'rules.rules[0].expression.op')]").isNotEmpty());
    }

    @Test
    void staleUpdatesAreRejected() throws Exception {
        UUID v = draft(code(), author)[1];
        String stale = "{\"rowVersion\":0,\"config\":{},\"formSchema\":{\"sections\":[]},\"documentRequirements\":[],\"workflowStages\":[],"
                + "\"rules\":{\"dslVersion\":\"1.0\",\"params\":{},\"rules\":[]}}";
        putJson("/api/v1/admin/scheme-versions/" + v, stale, author)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("STALE_UPDATE"));
    }

    @Test
    void publishedVersionsAreImmutableAndANewApprovalRetiresThePreviousOne() throws Exception {
        String code = code();
        UUID v1 = published(code);
        String empty = "{\"rowVersion\":1,\"config\":{},\"formSchema\":{\"sections\":[]},\"documentRequirements\":[],\"workflowStages\":[],"
                + "\"rules\":{\"dslVersion\":\"1.0\",\"params\":{},\"rules\":[]}}";
        putJson("/api/v1/admin/scheme-versions/" + v1, empty, author)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("INVALID_STATUS"));
        // The database refuses changes too, even outside the application.
        assertThatThrownBy(() -> jdbc.sql("UPDATE scheme_versions SET config_json = '{}' WHERE id = ?").param(v1).update())
                .hasMessageContaining("immutable");
        assertThatThrownBy(() -> jdbc.sql("DELETE FROM scheme_versions WHERE id = ?").param(v1).update())
                .hasMessageContaining("cannot be deleted");

        UUID schemeId = jdbc.sql("SELECT scheme_id FROM scheme_versions WHERE id = ?").param(v1).query(UUID.class).single();
        JsonNode copy = body(postJson("/api/v1/admin/schemes/" + schemeId + "/versions",
                "{\"academicYear\":\"2026-27\",\"copyFromVersionId\":\"" + v1 + "\"}", author).andExpect(status().isCreated()));
        assertThat(copy.get("versionNo").asInt()).isEqualTo(2);
        UUID v2 = UUID.fromString(copy.get("id").asString());
        postJson("/api/v1/admin/scheme-versions/" + v2 + "/submit", "{}", author).andExpect(status().isOk());
        postJson("/api/v1/admin/scheme-versions/" + v2 + "/approve", "{\"acknowledgeUnverifiedRules\":true}", reviewer).andExpect(status().isOk());

        getWith("/api/v1/admin/scheme-versions/" + v1, author).andExpect(jsonPath("$.data.status").value("RETIRED"));
        getWith("/api/v1/schemes/" + code).andExpect(jsonPath("$.data.item.versionNo").value(2));

        postJson("/api/v1/admin/scheme-versions/" + v2 + "/retire", "{\"notes\":\"Test cleanup\"}", reviewer)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("RETIRED"));
        getWith("/api/v1/schemes/" + code).andExpect(status().isNotFound());
    }

    @Test
    void onlySchemeAdminsCanConfigureSchemesButAnyoneCanReadTheCatalogue() throws Exception {
        getWith("/api/v1/schemes").andExpect(status().isOk());
        getWith("/api/v1/admin/schemes").andExpect(status().isUnauthorized());
        String applicant = uniqueEmail("app");
        registerVerified(applicant);
        Cookie a = login(applicant, PASSWORD);
        getWith("/api/v1/admin/schemes", a).andExpect(status().isForbidden());
        Cookie sys = loginAsNewUser(new GrantSpec(Role.SYSTEM_ADMIN, ScopeType.GLOBAL, null));
        postJson("/api/v1/admin/schemes", "{}", sys).andExpect(status().isForbidden());
        // Scheme admins have no access to user administration (Conflict 2 split).
        getWith("/api/v1/admin/users", author).andExpect(status().isForbidden());
        getWith("/api/v1/admin/schemes", author).andExpect(status().isOk());
    }

    @Test
    void duplicateSchemeCodeIsRejected() throws Exception {
        String code = code();
        draft(code, author);
        @SuppressWarnings("unchecked")
        Map<String, Object> s = (Map<String, Object>) seed().get("scheme");
        s.put("code", code);
        postJson("/api/v1/admin/schemes", json.writeValueAsString(s), reviewer)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("SCHEME_CODE_IN_USE"));
    }

    @Test
    void seedingPathCreatesAVersionInReviewThatIsNeverAutoPublished() throws Exception {
        String doc = json.writeValueAsString(seed()).replace("\"PMS-ST\"", "\"" + code() + "\"");
        UUID v = provisioningApi.createFromDocument(doc, authorId);
        provisioningApi.submit(v, authorId);
        getWith("/api/v1/admin/scheme-versions/" + v, author)
                .andExpect(jsonPath("$.data.status").value("IN_REVIEW"))
                .andExpect(jsonPath("$.data.unverifiedRules").value(1))
                .andExpect(jsonPath("$.data.unverifiedParams").value(1))
                .andExpect(jsonPath("$.data.readiness.valid").value(true));
        assertThat(jdbc.sql("SELECT count(*) FROM scheme_versions WHERE id = ? AND status = 'PUBLISHED'").param(v).query(Integer.class).single()).isZero();
    }
}
