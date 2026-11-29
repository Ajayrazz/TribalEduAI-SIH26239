package in.tribaleduai.api.identity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Public API for creating users outside the HTTP flows: DEMO seeding and first-admin bootstrap. */
public interface UserProvisioning {

    record GrantSpec(Role role, ScopeType scopeType, UUID scopeId) {}

    Optional<UUID> findUserId(String email);

    /** Creates an ACTIVE, email-verified user with the given password and grants (DEMO seeding). */
    UUID createActiveUser(String email, String rawPassword, String locale, List<GrantSpec> grants, boolean demo);

    /** Creates a pending user and emails an account set-up code (first SYSTEM_ADMIN bootstrap). */
    UUID createPendingUserWithSetupCode(String email, String locale, List<GrantSpec> grants);

    boolean anyUserWithRole(Role role);
}
