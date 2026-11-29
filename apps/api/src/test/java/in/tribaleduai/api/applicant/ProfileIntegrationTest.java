package in.tribaleduai.api.applicant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.tribaleduai.api.identity.Role;
import in.tribaleduai.api.identity.ScopeType;
import in.tribaleduai.api.identity.UserProvisioning.GrantSpec;
import in.tribaleduai.api.support.AuthSupport;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.ResultActions;

/** FR-PROF-01: completeness, encryption, masked bank reference, optimistic locking, field history, ownership. */
class ProfileIntegrationTest extends AuthSupport {

    @Autowired JdbcClient jdbc;
    UUID stateId;
    UUID districtId;
    UUID otherStateDistrictId;
    UUID institutionId;

    @BeforeEach
    void ref() {
        String s = UUID.randomUUID().toString().substring(0, 6);
        stateId = jdbc.sql("INSERT INTO states (code, name) VALUES (?, 'Test State') RETURNING id").param("P" + s).query(UUID.class).single();
        UUID other = jdbc.sql("INSERT INTO states (code, name) VALUES (?, 'Other State') RETURNING id").param("Q" + s).query(UUID.class).single();
        districtId = jdbc.sql("INSERT INTO districts (state_id, code, name) VALUES (?, 'D', 'Test District') RETURNING id").param(stateId).query(UUID.class).single();
        otherStateDistrictId = jdbc.sql("INSERT INTO districts (state_id, code, name) VALUES (?, 'D', 'Elsewhere') RETURNING id").param(other).query(UUID.class).single();
        institutionId = jdbc.sql("INSERT INTO institutions (code, name, category, district_id) VALUES (?, 'Test College', 'GOVERNMENT', ?) RETURNING id")
                .param("C" + s).param(districtId).query(UUID.class).single();
    }

    private String full(long version, UUID district) {
        return """
                {"rowVersion":%d,"fullName":"Sita Murmu","dateOfBirth":"2005-06-15","gender":"FEMALE","mobile":"9876543210",
                 "addressLine":"Village Demo, Post Demo","pinCode":"834001","stateId":"%s","districtId":"%s","stCommunity":"Santhal",
                 "isPvtg":false,"hasDisability":false,"institutionId":"%s","courseLevel":"UG","courseName":"B.Sc","currentYearOfStudy":2,
                 "lastExamPercentage":72.5,"annualFamilyIncomeRupees":180000,"bankIfsc":"SBIN0001234","bankAccountLast4":"4321",
                 "bankHolderIsApplicant":true,"aadhaarSeededDeclared":true,"bankAccountNumber":"123456789012"}
                """.formatted(version, stateId, district, institutionId);
    }

    private ResultActions putProfile(Cookie s, String json) throws Exception {
        return mvc.perform(put("/api/v1/me/profile").with(csrf()).with(ip(randomIp())).cookie(s)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private Cookie applicant() throws Exception {
        String email = uniqueEmail("prof");
        registerVerified(email);
        return login(email, PASSWORD);
    }

    @Test
    void completenessEncryptionMaskingAndHistory() throws Exception {
        Cookie s = applicant();
        getWith("/api/v1/me/profile", s).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completenessPercent").value(0))
                .andExpect(jsonPath("$.data.rowVersion").value(0));
        putProfile(s, full(0, districtId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completenessPercent").value(100))
                .andExpect(jsonPath("$.data.dateOfBirth").value("2005-06-15"))
                .andExpect(jsonPath("$.data.bankAccountMasked").value("XXXXXXXX4321"))
                .andExpect(jsonPath("$.data.annualFamilyIncomeRupees").value(180000))
                .andExpect(jsonPath("$.data.institutionName").value("Test College"))
                .andExpect(jsonPath("$.data.rowVersion").value(1));

        byte[] dob = jdbc.sql("SELECT date_of_birth_enc FROM applicant_profiles WHERE full_name = 'Sita Murmu' ORDER BY updated_at DESC LIMIT 1")
                .query(byte[].class).single();
        assertThat(new String(dob, java.nio.charset.StandardCharsets.ISO_8859_1)).doesNotContain("2005-06-15");
        Long income = jdbc.sql("SELECT annual_family_income_minor FROM applicant_profiles WHERE full_name = 'Sita Murmu' ORDER BY updated_at DESC LIMIT 1")
                .query(Long.class).single();
        assertThat(income).isEqualTo(18_000_000L); // stored in paise (R§4.1: money as integer minor units)

        getWith("/api/v1/me/profile/history", s).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].changedFields.length()").value(21))
                .andExpect(jsonPath("$.data[0].changedBySelf").value(true));
    }

    @Test
    void staleRowVersionIsRejected() throws Exception {
        Cookie s = applicant();
        getWith("/api/v1/me/profile", s);
        putProfile(s, full(0, districtId)).andExpect(status().isOk());
        putProfile(s, full(0, districtId).replace("Sita Murmu", "Other Name"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("STALE_UPDATE"));
    }

    @Test
    void invalidReferencesAndFormatsAreFieldErrors() throws Exception {
        Cookie s = applicant();
        getWith("/api/v1/me/profile", s);
        putProfile(s, full(0, otherStateDistrictId))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.fieldErrors[0].field").value("districtId"));
        putProfile(s, full(0, districtId).replace("SBIN0001234", "BAD-IFSC"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.fieldErrors[0].field").value("bankIfsc"));
        putProfile(s, full(0, districtId).replace("\"4321\"", "\"123456789012\""))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.fieldErrors[0].field").value("bankAccountLast4"));
    }

    @Test
    void eachApplicantSeesOnlyTheirOwnProfileAndOfficersHaveNone() throws Exception {
        Cookie a = applicant();
        getWith("/api/v1/me/profile", a);
        putProfile(a, full(0, districtId)).andExpect(status().isOk());
        Cookie b = applicant();
        getWith("/api/v1/me/profile", b).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").doesNotExist())
                .andExpect(jsonPath("$.data.completenessPercent").value(0));
        Cookie officer = loginAsNewUser(new GrantSpec(Role.MINISTRY_SCRUTINY_OFFICER, ScopeType.GLOBAL, null));
        getWith("/api/v1/me/profile", officer).andExpect(status().isForbidden());
    }
}
