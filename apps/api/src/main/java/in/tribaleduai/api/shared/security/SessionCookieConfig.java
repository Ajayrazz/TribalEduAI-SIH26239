package in.tribaleduai.api.shared.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

/**
 * Explicit session cookie policy. Spring Boot 4's server.servlet.session.cookie.* settings were found NOT to reach the
 * Spring Session cookie (DEF-012), so the policy is set here and asserted by AuthFlowIntegrationTest.
 */
@Configuration
public class SessionCookieConfig {

    public static final String COOKIE_NAME = "TEA_SESSION";

    @Bean
    public CookieSerializer cookieSerializer(@Value("${server.servlet.session.cookie.secure:false}") boolean secure) {
        DefaultCookieSerializer s = new DefaultCookieSerializer();
        s.setCookieName(COOKIE_NAME);
        s.setCookiePath("/");
        s.setUseHttpOnlyCookie(true);
        s.setSameSite("Lax");
        s.setUseSecureCookie(secure);
        return s;
    }
}
