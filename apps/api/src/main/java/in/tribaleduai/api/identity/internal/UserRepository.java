package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.identity.Role;
import in.tribaleduai.api.identity.RoleGrant;
import in.tribaleduai.api.identity.ScopeType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class UserRepository {

    record UserRow(UUID id, String email, String passwordHash, String status, OffsetDateTime emailVerifiedAt, String locale,
                   int failedLoginCount, OffsetDateTime lockedUntil, boolean demo, OffsetDateTime createdAt) {

        boolean lockedNow() {
            return lockedUntil != null && lockedUntil.isAfter(OffsetDateTime.now());
        }
    }

    private static final String COLS = """
            id, email_norm, password_hash, status, email_verified_at, preferred_locale, failed_login_count, locked_until, is_demo, created_at""";

    private final JdbcClient jdbc;

    UserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    static String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    Optional<UserRow> findByEmail(String email) {
        return jdbc.sql("SELECT " + COLS + " FROM users WHERE email_norm = ?").param(normalize(email)).query(UserRepository::map).optional();
    }

    Optional<UserRow> findById(UUID id) {
        return jdbc.sql("SELECT " + COLS + " FROM users WHERE id = ?").param(id).query(UserRepository::map).optional();
    }

    UUID insert(String email, String passwordHash, String status, String locale, boolean demo, boolean verified) {
        return jdbc.sql("""
                INSERT INTO users (email_norm, password_hash, status, preferred_locale, is_demo, email_verified_at)
                VALUES (:e, :h, :s, :l, :d, CASE WHEN :v THEN now() END) RETURNING id
                """).param("e", normalize(email)).param("h", passwordHash).param("s", status).param("l", locale)
                .param("d", demo).param("v", verified).query(UUID.class).single();
    }

    void activate(UUID id) {
        jdbc.sql("""
                UPDATE users SET status = 'ACTIVE', email_verified_at = COALESCE(email_verified_at, now()),
                    updated_at = now(), row_version = row_version + 1 WHERE id = ? AND status <> 'DISABLED'
                """).param(id).update();
    }

    void setPassword(UUID id, String hash) {
        jdbc.sql("UPDATE users SET password_hash = ?, failed_login_count = 0, locked_until = NULL, updated_at = now(), row_version = row_version + 1 WHERE id = ?")
                .param(hash).param(id).update();
    }

    void setStatus(UUID id, String status) {
        jdbc.sql("UPDATE users SET status = ?, updated_at = now(), row_version = row_version + 1 WHERE id = ?").param(status).param(id).update();
    }

    void setLocale(UUID id, String locale) {
        jdbc.sql("UPDATE users SET preferred_locale = ?, updated_at = now() WHERE id = ?").param(locale).param(id).update();
    }

    /** Increments failures; locks the account when the threshold is reached. Returns true if it is now locked. */
    boolean recordFailure(UUID id, int maxFailures, Duration lock) {
        return jdbc.sql("""
                UPDATE users SET failed_login_count = failed_login_count + 1,
                    locked_until = CASE WHEN failed_login_count + 1 >= :max THEN now() + make_interval(secs => :secs) ELSE locked_until END
                WHERE id = :id RETURNING locked_until IS NOT NULL AND locked_until > now()
                """)
                .param("max", maxFailures).param("secs", lock.toSeconds()).param("id", id).query(Boolean.class).single();
    }

    void resetFailures(UUID id) {
        jdbc.sql("UPDATE users SET failed_login_count = 0, locked_until = NULL WHERE id = ? AND (failed_login_count > 0 OR locked_until IS NOT NULL)")
                .param(id).update();
    }

    List<RoleGrant> grants(UUID userId) {
        return jdbc.sql("SELECT id, role_code, scope_type, scope_id FROM user_roles WHERE user_id = ? ORDER BY granted_at, id").param(userId)
                .query((rs, n) -> new RoleGrant(rs.getObject(1, UUID.class), Role.valueOf(rs.getString(2)),
                        ScopeType.valueOf(rs.getString(3)), rs.getObject(4, UUID.class))).list();
    }

    UUID insertGrant(UUID userId, Role role, ScopeType scopeType, UUID scopeId, UUID grantedBy) {
        return jdbc.sql("""
                INSERT INTO user_roles (user_id, role_code, scope_type, scope_id, granted_by) VALUES (?, ?, ?, ?, ?) RETURNING id
                """).param(userId).param(role.name()).param(scopeType.name()).param(scopeId).param(grantedBy).query(UUID.class).single();
    }

    boolean deleteGrant(UUID userId, UUID grantId) {
        return jdbc.sql("DELETE FROM user_roles WHERE id = ? AND user_id = ?").param(grantId).param(userId).update() == 1;
    }

    List<String> allowedScopes(Role role) {
        return List.of(jdbc.sql("SELECT scope_types FROM roles WHERE code = ?").param(role.name()).query(String.class).single().split(","));
    }

    boolean anyWithRole(Role role) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM user_roles WHERE role_code = ?)").param(role.name()).query(Boolean.class).single();
    }

    List<UserRow> search(String emailFragment, int limit) {
        String like = "%" + (emailFragment == null ? "" : normalize(emailFragment).replace("%", "").replace("_", "")) + "%";
        return jdbc.sql("SELECT " + COLS + " FROM users WHERE email_norm LIKE ? ORDER BY created_at DESC LIMIT ?")
                .param(like).param(limit).query(UserRepository::map).list();
    }

    private static UserRow map(ResultSet rs, int n) throws SQLException {
        return new UserRow(rs.getObject("id", UUID.class), rs.getString("email_norm"), rs.getString("password_hash"),
                rs.getString("status"), rs.getObject("email_verified_at", OffsetDateTime.class), rs.getString("preferred_locale"),
                rs.getInt("failed_login_count"), rs.getObject("locked_until", OffsetDateTime.class), rs.getBoolean("is_demo"),
                rs.getObject("created_at", OffsetDateTime.class));
    }
}
