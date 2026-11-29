package in.tribaleduai.api.identity;

import in.tribaleduai.api.reference.ReferenceLookup;
import in.tribaleduai.api.reference.ReferenceLookup.InstitutionRef;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Decides whether a scoped grant covers an institution (RBAC + scope, R§8.3). Used by later phases to filter work queues and
 * to authorise every object access server-side: an institution officer sees only their institution, a district officer only
 * institutions in their district, a state officer only institutions in their state.
 */
@Component
public class JurisdictionPolicy {

    private final ReferenceLookup reference;

    public JurisdictionPolicy(ReferenceLookup reference) {
        this.reference = reference;
    }

    public boolean covers(RoleGrant grant, UUID institutionId) {
        if (grant.scopeType() == ScopeType.GLOBAL) {
            return true;
        }
        Optional<InstitutionRef> inst = reference.institution(institutionId);
        if (inst.isEmpty()) {
            return false;
        }
        return switch (grant.scopeType()) {
            case INSTITUTION -> inst.get().id().equals(grant.scopeId());
            case DISTRICT -> inst.get().districtId().equals(grant.scopeId());
            case STATE -> inst.get().stateId().equals(grant.scopeId());
            default -> false; // SCHEME scope is checked against the application's scheme (Phase 3+)
        };
    }

    /** True if the user holds {@code role} with a grant covering the institution. */
    public boolean canAct(AuthenticatedUser user, Role role, UUID institutionId) {
        return user.grantsFor(role).stream().anyMatch(g -> covers(g, institutionId));
    }
}
