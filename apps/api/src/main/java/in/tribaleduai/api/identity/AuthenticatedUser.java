package in.tribaleduai.api.identity;

import java.io.Serializable;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.AuthenticatedPrincipal;

/**
 * Principal stored in the server-side session. {@link #getName()} is the user id, which Spring Session indexes so that all
 * sessions of a user can be revoked (logout everywhere, disable, password reset, role change).
 */
public record AuthenticatedUser(UUID id, String email, String locale, List<RoleGrant> grants, boolean demo)
        implements AuthenticatedPrincipal, Serializable {

    @Override
    public String getName() {
        return id.toString();
    }

    public boolean has(Role role) {
        return grants.stream().anyMatch(g -> g.role() == role);
    }

    public List<RoleGrant> grantsFor(Role role) {
        return grants.stream().filter(g -> g.role() == role).toList();
    }
}
