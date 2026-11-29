package in.tribaleduai.api.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.tribaleduai.api.support.AuthSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;

/** FR-AUTH-01/04 and the approved email-OTP design (hashed, expiring, attempt-limited, single-use, rate-limited). */
class AuthFlowIntegrationTest extends AuthSupport {

    @Autowired JdbcClient jdbc;

    private String body(String email) {
        return "{\"email\":\"%s\",\"password\":\"%s\",\"locale\":\"en\"}".formatted(email, PASSWORD);
    }

    @Test
    void registerVerifyLoginMeLogout() throws Exception {
        String email = uniqueEmail("flow");
        postJson("/api/v1/auth/register", body(email)).andExpect(status().isAccepted());
        // cannot sign in before verifying
        postJson("/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("EMAIL_NOT_VERIFIED"));
        String code = mail.lastCode(email);
        postJson("/api/v1/auth/verify-email", "{\"email\":\"%s\",\"code\":\"%s\"}".formatted(email, code)).andExpect(status().isOk());
        // single use
        postJson("/api/v1/auth/verify-email", "{\"email\":\"%s\",\"code\":\"%s\"}".formatted(email, code))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("INVALID_OR_EXPIRED_CODE"));

        var loginRes = postJson("/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD))
                .andExpect(status().isOk()).andReturn().getResponse();
        String setCookie = loginRes.getHeaders("Set-Cookie").stream().filter(h -> h.startsWith("TEA_SESSION=")).findFirst().orElseThrow();
        assertThat(setCookie).contains("HttpOnly").contains("SameSite=Lax").contains("Path=/");
        Cookie session = loginRes.getCookie("TEA_SESSION");
        getWith("/api/v1/me", session).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(email))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.roles[0].role").value("APPLICANT"));
        postJson("/api/v1/auth/logout", "{}", session).andExpect(status().isNoContent());
        getWith("/api/v1/me", session).andExpect(status().isUnauthorized());
    }

    @Test
    void otpIsStoredOnlyAsKeyedHash() throws Exception {
        String email = uniqueEmail("hash");
        postJson("/api/v1/auth/register", body(email));
        String code = mail.lastCode(email);
        String stored = jdbc.sql("SELECT o.otp_hash FROM email_otps o JOIN users u ON u.id = o.user_id WHERE u.email_norm = ?")
                .param(email).query(String.class).single();
        assertThat(stored).hasSize(64).doesNotContain(code);
    }

    @Test
    void wrongCodesExhaustAttemptsAndExpiredCodesFail() throws Exception {
        String email = uniqueEmail("attempts");
        postJson("/api/v1/auth/register", body(email));
        String code = mail.lastCode(email);
        String wrong = code.equals("000000") ? "111111" : "000000";
        for (int i = 0; i < 5; i++) {
            postJson("/api/v1/auth/verify-email", "{\"email\":\"%s\",\"code\":\"%s\"}".formatted(email, wrong)).andExpect(status().isBadRequest());
        }
        // correct code no longer accepted after the attempt limit
        postJson("/api/v1/auth/verify-email", "{\"email\":\"%s\",\"code\":\"%s\"}".formatted(email, code)).andExpect(status().isBadRequest());

        String email2 = uniqueEmail("expired");
        postJson("/api/v1/auth/register", body(email2));
        String code2 = mail.lastCode(email2);
        jdbc.sql("UPDATE email_otps SET expires_at = now() - interval '1 minute' WHERE user_id = (SELECT id FROM users WHERE email_norm = ?)")
                .param(email2).update();
        postJson("/api/v1/auth/verify-email", "{\"email\":\"%s\",\"code\":\"%s\"}".formatted(email2, code2)).andExpect(status().isBadRequest());
    }

    @Test
    void resendHasCooldown() throws Exception {
        String email = uniqueEmail("resend");
        postJson("/api/v1/auth/register", body(email));
        int before = mail.to(email).size();
        postJson("/api/v1/auth/resend-verification", "{\"email\":\"%s\"}".formatted(email)).andExpect(status().isAccepted());
        assertThat(mail.to(email)).hasSize(before); // within the 60 s cooldown: same response, no new code
    }

    @Test
    void existingEmailGetsSameResponseAndNoticeEmail() throws Exception {
        String email = uniqueEmail("dupe");
        registerVerified(email);
        postJson("/api/v1/auth/register", body(email)).andExpect(status().isAccepted());
        assertThat(mail.last(email).orElseThrow().templateCode()).isEqualTo("ACCOUNT_ALREADY_EXISTS");
    }

    @Test
    void weakPasswordIsRejectedWithFieldError() throws Exception {
        postJson("/api/v1/auth/register", "{\"email\":\"%s\",\"password\":\"password123\"}".formatted(uniqueEmail("weak")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("password"));
    }

    @Test
    void unknownEmailAndWrongPasswordLookIdentical() throws Exception {
        String email = uniqueEmail("ident");
        registerVerified(email);
        postJson("/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"Wrong-password-123\"}".formatted(email))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"));
        postJson("/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"Wrong-password-123\"}".formatted(uniqueEmail("nobody")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void accountLocksAfterRepeatedFailuresAndIsAudited() throws Exception {
        String email = uniqueEmail("lock");
        registerVerified(email);
        for (int i = 0; i < 5; i++) {
            postJson("/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"Wrong-password-123\"}".formatted(email));
        }
        postJson("/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD))
                .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.error.code").value("ACCOUNT_TEMPORARILY_LOCKED"));
        Integer locked = jdbc.sql("SELECT count(*) FROM audit_events WHERE action = 'ACCOUNT_LOCKED' AND resource_id = (SELECT id::text FROM users WHERE email_norm = ?)")
                .param(email).query(Integer.class).single();
        assertThat(locked).isEqualTo(1);
    }

    @Test
    void passwordResetChangesPasswordAndRevokesAllSessions() throws Exception {
        String email = uniqueEmail("reset");
        registerVerified(email);
        Cookie oldSession = login(email, PASSWORD);
        postJson("/api/v1/auth/password-reset/request", "{\"email\":\"%s\"}".formatted(uniqueEmail("unknown"))).andExpect(status().isAccepted());
        postJson("/api/v1/auth/password-reset/request", "{\"email\":\"%s\"}".formatted(email)).andExpect(status().isAccepted());
        String code = mail.lastCode(email);
        String newPw = "Brand-new-Passphrase-42";
        postJson("/api/v1/auth/password-reset/confirm", "{\"email\":\"%s\",\"code\":\"%s\",\"newPassword\":\"%s\"}".formatted(email, code, newPw))
                .andExpect(status().isOk());
        getWith("/api/v1/me", oldSession).andExpect(status().isUnauthorized());
        postJson("/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)).andExpect(status().isUnauthorized());
        login(email, newPw);
    }

    @Test
    void loginRequiresCsrfToken() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@example.test\",\"password\":\"x\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void registrationIsRateLimitedPerEmail() throws Exception {
        String email = uniqueEmail("rl");
        for (int i = 0; i < 3; i++) {
            postJson("/api/v1/auth/register", body(email));
        }
        postJson("/api/v1/auth/register", body(email))
                .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.error.code").value("RATE_LIMITED"));
    }
}
