package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.identity.AuthenticatedUser;
import in.tribaleduai.api.identity.Role;
import in.tribaleduai.api.identity.ScopeType;
import in.tribaleduai.api.identity.internal.OtpService.Purpose;
import in.tribaleduai.api.identity.internal.OtpService.VerifyResult;
import in.tribaleduai.api.identity.internal.UserRepository.UserRow;
import in.tribaleduai.api.notification.EmailTemplate;
import in.tribaleduai.api.notification.NotificationService;
import in.tribaleduai.api.shared.config.AppProperties;
import in.tribaleduai.api.shared.ratelimit.RateLimiter;
import in.tribaleduai.api.shared.web.ApiError;
import in.tribaleduai.api.shared.web.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registration, email OTP verification, login and password reset (FR-AUTH-01/04, approved OTP design 2026-11-28).
 * Responses never reveal whether an email has an account, except after a correct password.
 */
@Service
class AuthService {

    static final String GENERIC_OTP_ERROR = "The code is invalid or has expired.";
    private final UserRepository users;
    private final OtpService otps;
    private final PasswordEncoder encoder;
    private final PasswordPolicy policy;
    private final NotificationService notifications;
    private final RateLimiter rateLimiter;
    private final IdentityAudit audit;
    private final SessionRevoker revoker;
    private final SecurityContextRepository contextRepository;
    private final SessionAuthenticationStrategy sessionStrategy;
    private final AppProperties.Auth cfg;
    private final String dummyHash;

    AuthService(UserRepository users, OtpService otps, PasswordEncoder encoder, PasswordPolicy policy,
                NotificationService notifications, RateLimiter rateLimiter, IdentityAudit audit, SessionRevoker revoker,
                SecurityContextRepository contextRepository, SessionAuthenticationStrategy sessionStrategy, AppProperties props) {
        this.users = users;
        this.otps = otps;
        this.encoder = encoder;
        this.policy = policy;
        this.notifications = notifications;
        this.rateLimiter = rateLimiter;
        this.audit = audit;
        this.revoker = revoker;
        this.contextRepository = contextRepository;
        this.sessionStrategy = sessionStrategy;
        this.cfg = props.auth();
        // Used to spend equal time on unknown emails (no user enumeration through timing).
        this.dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    void register(String email, String password, String locale, String ip) {
        rateLimiter.check("register-ip", ip, 10, Duration.ofHours(1));
        rateLimiter.check("register-email", UserRepository.normalize(email), 3, Duration.ofHours(1));
        policy.violation(password, email).ifPresent(msg -> {
            throw validation("password", "WEAK_PASSWORD", msg);
        });
        Optional<UserRow> existing = users.findByEmail(email);
        if (existing.isPresent()) {
            // Same response as a new registration; the owner is told by email instead.
            notifications.sendEmail(existing.get().email(), EmailTemplate.ACCOUNT_ALREADY_EXISTS, existing.get().locale());
            audit.recordAnonymous("REGISTRATION_EXISTING_EMAIL", email, ip);
            return;
        }
        UUID id = users.insert(email, encoder.encode(password), "PENDING_VERIFICATION", locale, false, false);
        users.insertGrant(id, Role.APPLICANT, ScopeType.GLOBAL, null, null);
        otps.issue(id, Purpose.EMAIL_VERIFICATION).ifPresent(code -> notifications.sendEmail(
                UserRepository.normalize(email), EmailTemplate.EMAIL_VERIFICATION_OTP, locale, code, otps.ttl().toMinutes()));
        audit.record("USER_REGISTERED", id, id, null, ip);
    }

    @Transactional(noRollbackFor = ApiException.class)
    void verifyEmail(String email, String code, String ip) {
        rateLimiter.check("otp-verify-ip", ip, 30, Duration.ofHours(1));
        UserRow user = users.findByEmail(email).orElseThrow(() -> otpError());
        if (!"PENDING_VERIFICATION".equals(user.status()) || user.emailVerifiedAt() != null) {
            throw otpError();
        }
        if (otps.verify(user.id(), Purpose.EMAIL_VERIFICATION, code) != VerifyResult.OK) {
            audit.record("OTP_VERIFICATION_FAILED", null, user.id(), "EMAIL_VERIFICATION", ip);
            throw otpError();
        }
        users.activate(user.id());
        audit.record("EMAIL_VERIFIED", user.id(), user.id(), null, ip);
    }

    @Transactional
    void resendVerification(String email, String ip) {
        rateLimiter.check("otp-send-ip", ip, 20, Duration.ofHours(1));
        users.findByEmail(email).filter(u -> "PENDING_VERIFICATION".equals(u.status()) && u.passwordHash() != null)
                .ifPresent(u -> otps.issue(u.id(), Purpose.EMAIL_VERIFICATION).ifPresent(code -> notifications.sendEmail(
                        u.email(), EmailTemplate.EMAIL_VERIFICATION_OTP, u.locale(), code, otps.ttl().toMinutes())));
    }

    @Transactional(noRollbackFor = ApiException.class)
    AuthenticatedUser login(String email, String password, String ip, HttpServletRequest req, HttpServletResponse res) {
        rateLimiter.check("login-ip", ip, 30, Duration.ofMinutes(1));
        Optional<UserRow> found = users.findByEmail(email);
        if (found.isEmpty() || found.get().passwordHash() == null) {
            encoder.matches(password == null ? "" : password, dummyHash);
            audit.recordAnonymous("LOGIN_FAILED", email, ip);
            throw invalidCredentials();
        }
        UserRow user = found.get();
        if (user.lockedNow()) {
            audit.record("LOGIN_BLOCKED_LOCKED", null, user.id(), null, ip);
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "ACCOUNT_TEMPORARILY_LOCKED",
                    "Too many failed attempts. Try again later or reset your password.");
        }
        if (password == null || !encoder.matches(password, user.passwordHash())) {
            boolean locked = users.recordFailure(user.id(), cfg.loginMaxFailures(), cfg.lockDuration());
            audit.record(locked ? "ACCOUNT_LOCKED" : "LOGIN_FAILED", null, user.id(), null, ip);
            throw invalidCredentials();
        }
        users.resetFailures(user.id());
        if ("DISABLED".equals(user.status())) {
            audit.record("LOGIN_BLOCKED_DISABLED", null, user.id(), null, ip);
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "This account has been disabled. Contact the helpdesk.");
        }
        if ("PENDING_VERIFICATION".equals(user.status())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED", "Verify your email address before signing in.");
        }
        if (encoder.upgradeEncoding(user.passwordHash())) {
            users.setPassword(user.id(), encoder.encode(password));
        }
        AuthenticatedUser principal = principal(user);
        var auth = new UsernamePasswordAuthenticationToken(principal, null,
                principal.grants().stream().map(g -> new SimpleGrantedAuthority(g.role().authority())).distinct().toList());
        sessionStrategy.onAuthentication(auth, req, res);
        SecurityContext ctx = SecurityContextHolder.getContextHolderStrategy().createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.getContextHolderStrategy().setContext(ctx);
        contextRepository.saveContext(ctx, req, res);
        audit.record("LOGIN_SUCCEEDED", user.id(), user.id(), null, ip);
        return principal;
    }

    @Transactional
    void requestPasswordReset(String email, String ip) {
        rateLimiter.check("otp-send-ip", ip, 20, Duration.ofHours(1));
        audit.recordAnonymous("PASSWORD_RESET_REQUESTED", email, ip);
        users.findByEmail(email).filter(u -> !"DISABLED".equals(u.status()))
                .ifPresent(u -> otps.issue(u.id(), Purpose.PASSWORD_RESET).ifPresent(code -> notifications.sendEmail(
                        u.email(), EmailTemplate.PASSWORD_RESET_OTP, u.locale(), code, otps.ttl().toMinutes())));
    }

    /** Also completes account set-up for admin-created officers (proves control of the email). Revokes all sessions. */
    @Transactional(noRollbackFor = ApiException.class)
    void confirmPasswordReset(String email, String code, String newPassword, String ip) {
        rateLimiter.check("otp-verify-ip", ip, 30, Duration.ofHours(1));
        policy.violation(newPassword, email).ifPresent(msg -> {
            throw validation("newPassword", "WEAK_PASSWORD", msg);
        });
        UserRow user = users.findByEmail(email).filter(u -> !"DISABLED".equals(u.status())).orElseThrow(() -> otpError());
        if (otps.verify(user.id(), Purpose.PASSWORD_RESET, code) != VerifyResult.OK) {
            audit.record("OTP_VERIFICATION_FAILED", null, user.id(), "PASSWORD_RESET", ip);
            throw otpError();
        }
        users.setPassword(user.id(), encoder.encode(newPassword));
        users.activate(user.id());
        int revoked = revoker.revokeAll(user.id());
        audit.record("PASSWORD_RESET_COMPLETED", user.id(), user.id(), "sessions revoked: " + revoked, ip);
    }

    AuthenticatedUser principal(UserRow user) {
        return new AuthenticatedUser(user.id(), user.email(), user.locale(), List.copyOf(users.grants(user.id())), user.demo());
    }

    private static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "The email or password is incorrect.");
    }

    private static ApiException otpError() {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_OR_EXPIRED_CODE", GENERIC_OTP_ERROR);
    }

    private static FieldValidationException validation(String field, String code, String message) {
        return new FieldValidationException(List.of(new ApiError.FieldError(field, code, message)));
    }
}
