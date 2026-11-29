package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.shared.config.AppProperties;
import in.tribaleduai.api.shared.crypto.KeyedHasher;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * One-time codes (approved design, 2026-11-28): CSPRNG 6-digit code, stored only as an HMAC, expiring, attempt-limited,
 * single use, a new code supersedes older ones, resend cooldown and an hourly cap per user and purpose.
 */
@Service
class OtpService {

    enum Purpose { EMAIL_VERIFICATION, PASSWORD_RESET }

    enum VerifyResult { OK, INVALID }

    private final JdbcClient jdbc;
    private final KeyedHasher hasher;
    private final AppProperties.Auth cfg;
    private final SecureRandom random = new SecureRandom();

    OtpService(JdbcClient jdbc, KeyedHasher hasher, AppProperties props) {
        this.jdbc = jdbc;
        this.hasher = hasher;
        this.cfg = props.auth();
    }

    /** Issues a new code, or returns empty when throttled (cooldown or hourly cap). Callers respond identically either way. */
    @Transactional
    Optional<String> issue(UUID userId, Purpose purpose, Duration ttl) {
        Boolean throttled = jdbc.sql("""
                SELECT count(*) FILTER (WHERE created_at > now() - make_interval(secs => :cooldown)) > 0
                    OR count(*) >= :max
                FROM email_otps WHERE user_id = :u AND purpose = :p AND created_at > now() - interval '1 hour'
                """).param("cooldown", cfg.otpResendCooldown().toSeconds()).param("max", cfg.otpMaxPerHour())
                .param("u", userId).param("p", purpose.name()).query(Boolean.class).single();
        if (Boolean.TRUE.equals(throttled)) {
            return Optional.empty();
        }
        jdbc.sql("UPDATE email_otps SET consumed_at = now() WHERE user_id = ? AND purpose = ? AND consumed_at IS NULL")
                .param(userId).param(purpose.name()).update();
        String code = String.format("%06d", random.nextInt(1_000_000));
        jdbc.sql("""
                INSERT INTO email_otps (user_id, purpose, otp_hash, expires_at, max_attempts)
                VALUES (:u, :p, :h, now() + make_interval(secs => :ttl), :max)
                """).param("u", userId).param("p", purpose.name()).param("h", hash(userId, purpose, code))
                .param("ttl", ttl.toSeconds()).param("max", cfg.otpMaxAttempts()).update();
        return Optional.of(code);
    }

    Optional<String> issue(UUID userId, Purpose purpose) {
        return issue(userId, purpose, cfg.otpTtl());
    }

    /** Verifies and consumes the latest live code. Wrong guesses count toward the attempt limit. */
    @Transactional
    VerifyResult verify(UUID userId, Purpose purpose, String code) {
        record Live(UUID id, String hash, int attempts, int max) {}
        Optional<Live> live = jdbc.sql("""
                SELECT id, otp_hash, attempts, max_attempts FROM email_otps
                WHERE user_id = ? AND purpose = ? AND consumed_at IS NULL AND expires_at > now()
                ORDER BY created_at DESC LIMIT 1 FOR UPDATE
                """).param(userId).param(purpose.name())
                .query((rs, n) -> new Live(rs.getObject(1, UUID.class), rs.getString(2), rs.getInt(3), rs.getInt(4))).optional();
        if (live.isEmpty() || live.get().attempts() >= live.get().max() || code == null || !code.matches("\\d{6}")) {
            live.ifPresent(l -> incrementAttempts(l.id()));
            return VerifyResult.INVALID;
        }
        if (!KeyedHasher.equal(live.get().hash(), hash(userId, purpose, code))) {
            incrementAttempts(live.get().id());
            return VerifyResult.INVALID;
        }
        jdbc.sql("UPDATE email_otps SET consumed_at = now() WHERE id = ?").param(live.get().id()).update();
        return VerifyResult.OK;
    }

    Duration ttl() {
        return cfg.otpTtl();
    }

    private void incrementAttempts(UUID otpId) {
        jdbc.sql("UPDATE email_otps SET attempts = attempts + 1 WHERE id = ?").param(otpId).update();
    }

    private String hash(UUID userId, Purpose purpose, String code) {
        return hasher.hash("otp", userId.toString(), purpose.name(), code);
    }
}
