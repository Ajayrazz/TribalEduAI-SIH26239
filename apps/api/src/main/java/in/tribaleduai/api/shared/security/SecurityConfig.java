package in.tribaleduai.api.shared.security;

import in.tribaleduai.api.shared.config.AppProperties;
import in.tribaleduai.api.shared.web.ApiError;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authorization.AuthorizationEventPublisher;
import org.springframework.security.authorization.SpringAuthorizationEventPublisher;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import tools.jackson.databind.ObjectMapper;

/**
 * Security baseline (R§8.3, D-014): server-side sessions (Spring Session + Redis, HttpOnly cookie), SPA CSRF protection,
 * closed-by-default authorisation, method security for role checks, and service-token auth for /internal/**.
 * Feature modules contribute logout handlers and listen to authorization events; this class depends on none of them.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final ObjectMapper objectMapper;

    public SecurityConfig(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Bean
    public CsrfTokenRepository csrfTokenRepository() {
        return CookieCsrfTokenRepository.withHttpOnlyFalse();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /** Applied on login: new session id (session fixation) and a fresh CSRF token. */
    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy(CsrfTokenRepository csrf) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(), new CsrfAuthenticationStrategy(csrf)));
    }

    /** Publishes AuthorizationDeniedEvent so denials can be audited (R§8.8). */
    @Bean
    public AuthorizationEventPublisher authorizationEventPublisher(ApplicationEventPublisher publisher) {
        return new SpringAuthorizationEventPublisher(publisher);
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AppProperties props, CsrfTokenRepository csrf,
                                            SecurityContextRepository contextRepository, List<LogoutHandler> logoutHandlers)
            throws Exception {
        http
                .csrf(c -> c.spa().csrfTokenRepository(csrf).ignoringRequestMatchers("/internal/**"))
                .securityContext(sc -> sc.securityContextRepository(contextRepository))
                .addFilterBefore(new InternalServiceTokenFilter(props.security().internalToken()), AuthorizationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/system/**", "/api/v1/auth/**", "/api/v1/reference/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        .requestMatchers("/internal/**").hasRole(InternalServiceTokenFilter.ROLE)
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/schemes", "/api/v1/schemes/**").permitAll()
                        // URL-level role checks run before request-body validation, so unauthorised callers get 403, never
                        // field errors (DEF-020). Controllers repeat the check with method security (defence in depth).
                        .requestMatchers("/api/v1/admin/users", "/api/v1/admin/users/**").hasRole("SYSTEM_ADMIN")
                        .requestMatchers("/api/v1/admin/schemes", "/api/v1/admin/schemes/**",
                                "/api/v1/admin/scheme-versions/**").hasRole("SCHEME_ADMIN")
                        .requestMatchers("/api/v1/admin/**").denyAll()
                        .anyRequest().authenticated())
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .logout(l -> {
                    l.logoutUrl("/api/v1/auth/logout").logoutSuccessHandler((req, res, a) -> res.setStatus(HttpServletResponse.SC_NO_CONTENT));
                    logoutHandlers.forEach(l::addLogoutHandler);
                })
                .headers(h -> h
                        .frameOptions(f -> f.deny())
                        .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) ->
                                write(res, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHENTICATED", "Please sign in to continue."))
                        .accessDeniedHandler((req, res, ex) ->
                                write(res, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN", "You do not have permission to perform this action.")));
        return http.build();
    }

    private void write(HttpServletResponse res, int status, String code, String message) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(res.getOutputStream(), ApiError.of(code, message));
    }
}
