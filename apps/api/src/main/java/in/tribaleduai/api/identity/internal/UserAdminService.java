package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.identity.Role;
import in.tribaleduai.api.identity.RoleGrant;
import in.tribaleduai.api.identity.ScopeType;
import in.tribaleduai.api.identity.UserProvisioning;
import in.tribaleduai.api.identity.internal.OtpService.Purpose;
import in.tribaleduai.api.identity.internal.UserRepository.UserRow;
import in.tribaleduai.api.notification.EmailTemplate;
import in.tribaleduai.api.notification.NotificationService;
import in.tribaleduai.api.reference.ReferenceLookup;
import in.tribaleduai.api.shared.web.ApiException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Officer account administration by SYSTEM_ADMIN (Conflicts 1–2). Enforces: role ↔ scope compatibility, existing scope
 * targets, separation of duties, no self-administration; revokes the target's sessions whenever their access changes.
 */
@Service
class UserAdminService implements UserProvisioning {

    static final Duration SETUP_CODE_TTL = Duration.ofHours(24);
    private final UserRepository users;
    private final OtpService otps;
    private final NotificationService notifications;
    private final ReferenceLookup reference;
    private final SessionRevoker revoker;
    private final IdentityAudit audit;
    private final PasswordEncoder encoder;

    UserAdminService(UserRepository users, OtpService otps, NotificationService notifications, ReferenceLookup reference,
                     SessionRevoker revoker, IdentityAudit audit, PasswordEncoder encoder) {
        this.users = users;
        this.otps = otps;
        this.notifications = notifications;
        this.reference = reference;
        this.revoker = revoker;
        this.audit = audit;
        this.encoder = encoder;
    }

    @Transactional
    UUID createOfficer(UUID adminId, String email, String locale, List<GrantSpec> grants, String ip) {
        if (grants == null || grants.isEmpty()) {
            throw ApiException.badRequest("ROLE_REQUIRED", "Assign at least one role.");
        }
        if (grants.stream().anyMatch(g -> g.role() == Role.APPLICANT)) {
            throw ApiException.badRequest("APPLICANT_SELF_REGISTERS", "Applicants register themselves; administrators create officer accounts only.");
        }
        if (users.findByEmail(email).isPresent()) {
            throw ApiException.conflict("EMAIL_IN_USE", "An account with this email already exists.");
        }
        validateGrantSet(List.of(), grants);
        UUID id = users.insert(email, null, "PENDING_VERIFICATION", locale, false, false);
        for (GrantSpec g : grants) {
            users.insertGrant(id, g.role(), g.scopeType(), g.scopeId(), adminId);
        }
        sendSetupCode(id, UserRepository.normalize(email), locale);
        audit.record("USER_CREATED_BY_ADMIN", adminId, id, rolesText(grants), ip);
        return id;
    }

    @Transactional
    UUID grant(UUID adminId, UUID userId, GrantSpec spec, String ip) {
        requireNotSelf(adminId, userId);
        UserRow user = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        List<RoleGrant> current = users.grants(user.id());
        if (current.stream().anyMatch(g -> g.role() == Role.APPLICANT) || spec.role() == Role.APPLICANT) {
            throw ApiException.badRequest("APPLICANT_ROLE_FIXED", "Applicant accounts cannot hold officer roles, and the applicant role cannot be granted.");
        }
        validateGrantSet(current.stream().map(g -> new GrantSpec(g.role(), g.scopeType(), g.scopeId())).toList(), List.of(spec));
        UUID grantId;
        try {
            grantId = users.insertGrant(userId, spec.role(), spec.scopeType(), spec.scopeId(), adminId);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw ApiException.conflict("GRANT_EXISTS", "This role is already granted with this scope.");
        }
        revoker.revokeAll(userId);
        audit.record("ROLE_GRANTED", adminId, userId, rolesText(List.of(spec)), ip);
        return grantId;
    }

    @Transactional
    void revoke(UUID adminId, UUID userId, UUID grantId, String ip) {
        requireNotSelf(adminId, userId);
        if (!users.deleteGrant(userId, grantId)) {
            throw ApiException.notFound("Role grant");
        }
        revoker.revokeAll(userId);
        audit.record("ROLE_REVOKED", adminId, userId, grantId.toString(), ip);
    }

    @Transactional
    void setDisabled(UUID adminId, UUID userId, boolean disabled, String ip) {
        requireNotSelf(adminId, userId);
        UserRow user = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        if (disabled) {
            users.setStatus(userId, "DISABLED");
            revoker.revokeAll(userId);
        } else {
            users.setStatus(userId, user.emailVerifiedAt() != null && user.passwordHash() != null ? "ACTIVE" : "PENDING_VERIFICATION");
        }
        audit.record(disabled ? "USER_DISABLED" : "USER_ENABLED", adminId, userId, null, ip);
    }

    // ---- UserProvisioning (DEMO seeding, bootstrap) ----

    @Override
    public Optional<UUID> findUserId(String email) {
        return users.findByEmail(email).map(UserRow::id);
    }

    @Override
    @Transactional
    public UUID createActiveUser(String email, String rawPassword, String locale, List<GrantSpec> grants, boolean demo) {
        validateGrantSet(List.of(), grants);
        UUID id = users.insert(email, encoder.encode(rawPassword), "ACTIVE", locale, demo, true);
        grants.forEach(g -> users.insertGrant(id, g.role(), g.scopeType(), g.scopeId(), null));
        audit.record(demo ? "DEMO_USER_SEEDED" : "USER_PROVISIONED", null, id, rolesText(grants), null);
        return id;
    }

    @Override
    @Transactional
    public UUID createPendingUserWithSetupCode(String email, String locale, List<GrantSpec> grants) {
        validateGrantSet(List.of(), grants);
        UUID id = users.insert(email, null, "PENDING_VERIFICATION", locale, false, false);
        grants.forEach(g -> users.insertGrant(id, g.role(), g.scopeType(), g.scopeId(), null));
        sendSetupCode(id, UserRepository.normalize(email), locale);
        audit.record("ADMIN_BOOTSTRAPPED", null, id, rolesText(grants), null);
        return id;
    }

    @Override
    public boolean anyUserWithRole(Role role) {
        return users.anyWithRole(role);
    }

    // ---- rules ----

    void validateGrantSet(List<GrantSpec> existing, List<GrantSpec> added) {
        List<GrantSpec> all = new ArrayList<>(existing);
        for (GrantSpec g : added) {
            List<String> allowed = users.allowedScopes(g.role());
            if (!allowed.contains(g.scopeType().name())) {
                throw ApiException.badRequest("INVALID_SCOPE_FOR_ROLE", g.role() + " can only be granted with scope " + String.join(" or ", allowed) + ".");
            }
            if ((g.scopeType() == ScopeType.GLOBAL) != (g.scopeId() == null)) {
                throw ApiException.badRequest("INVALID_SCOPE", "A " + g.scopeType() + " scope " + (g.scopeId() == null ? "needs" : "must not have") + " a scope id.");
            }
            if (g.scopeType() == ScopeType.SCHEME) {
                throw ApiException.badRequest("SCHEME_SCOPE_UNAVAILABLE", "Scheme-scoped roles become available once schemes exist (Phase 3). Use GLOBAL for now.");
            }
            if (g.scopeType() != ScopeType.GLOBAL && reference.scopeName(g.scopeType().name(), g.scopeId()).isEmpty()) {
                throw ApiException.badRequest("UNKNOWN_SCOPE", "The selected " + g.scopeType().name().toLowerCase() + " does not exist.");
            }
            for (GrantSpec other : all) {
                if (g.role().conflictsWith(other.role())) {
                    throw new ApiException(HttpStatus.CONFLICT, "SEPARATION_OF_DUTIES",
                            g.role() + " cannot be held together with " + other.role() + " (separation of duties).");
                }
            }
            all.add(g);
        }
    }

    private void sendSetupCode(UUID userId, String email, String locale) {
        otps.issue(userId, Purpose.PASSWORD_RESET, SETUP_CODE_TTL).ifPresent(code -> notifications.sendEmail(
                email, EmailTemplate.ACCOUNT_SETUP_OTP, locale, code, SETUP_CODE_TTL.toMinutes()));
    }

    private static void requireNotSelf(UUID adminId, UUID userId) {
        if (adminId.equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "SELF_ADMINISTRATION", "You cannot change your own roles or status.");
        }
    }

    private static String rolesText(List<GrantSpec> grants) {
        return grants.stream().map(g -> g.role() + "@" + g.scopeType() + (g.scopeId() == null ? "" : ":" + g.scopeId()))
                .reduce((a, b) -> a + "," + b).orElse("");
    }
}
