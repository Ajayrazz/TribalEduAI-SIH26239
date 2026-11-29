package in.tribaleduai.api.support;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import in.tribaleduai.api.IntegrationTestBase;
import in.tribaleduai.api.identity.UserProvisioning;
import in.tribaleduai.api.identity.UserProvisioning.GrantSpec;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Helpers for authenticated integration tests (real sessions in Redis, real CSRF, real OTP emails). */
public abstract class AuthSupport extends IntegrationTestBase {

    public static final String PASSWORD = "Correct-Horse-Battery-9";
    @Autowired protected MockMvc mvc;
    @Autowired protected CapturingEmailSender mail;
    @Autowired protected UserProvisioning provisioning;

    protected static String uniqueEmail(String prefix) {
        return prefix + "." + UUID.randomUUID().toString().substring(0, 8) + "@example.test";
    }

    /** Each test request gets its own client IP so per-IP rate limits do not interfere between tests. */
    protected static RequestPostProcessor ip(String ip) {
        return (MockHttpServletRequest r) -> {
            r.setRemoteAddr(ip);
            return r;
        };
    }

    protected static String randomIp() {
        var r = ThreadLocalRandom.current();
        return "10." + r.nextInt(256) + "." + r.nextInt(256) + "." + r.nextInt(1, 255);
    }

    protected ResultActions postJson(String path, String json, Cookie... cookies) throws Exception {
        MockHttpServletRequestBuilder b = post(path).with(csrf()).with(ip(randomIp())).contentType(MediaType.APPLICATION_JSON).content(json);
        if (cookies.length > 0) {
            b.cookie(cookies);
        }
        return mvc.perform(b);
    }

    protected ResultActions getWith(String path, Cookie... cookies) throws Exception {
        MockHttpServletRequestBuilder b = get(path).with(ip(randomIp()));
        if (cookies.length > 0) {
            b.cookie(cookies);
        }
        return mvc.perform(b);
    }

    /** Registers and verifies an applicant via the public API. */
    protected void registerVerified(String email) throws Exception {
        postJson("/api/v1/auth/register", "{\"email\":\"%s\",\"password\":\"%s\",\"locale\":\"en\"}".formatted(email, PASSWORD));
        postJson("/api/v1/auth/verify-email", "{\"email\":\"%s\",\"code\":\"%s\"}".formatted(email, mail.lastCode(email)));
    }

    /** Logs in and returns the session cookie. */
    protected Cookie login(String email, String password) throws Exception {
        var res = postJson("/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)).andReturn().getResponse();
        if (res.getStatus() != 200) {
            throw new AssertionError("login failed: " + res.getStatus() + " " + res.getContentAsString());
        }
        Cookie c = res.getCookie("TEA_SESSION");
        if (c == null) {
            throw new AssertionError("no session cookie; cookies=" + java.util.Arrays.stream(res.getCookies()).map(Cookie::getName).toList()
                    + " set-cookie=" + res.getHeaders("Set-Cookie"));
        }
        return c;
    }

    protected Cookie loginAsNewUser(GrantSpec... grants) throws Exception {
        String email = uniqueEmail("user");
        provisioning.createActiveUser(email, PASSWORD, "en", List.of(grants), false);
        return login(email, PASSWORD);
    }
}
