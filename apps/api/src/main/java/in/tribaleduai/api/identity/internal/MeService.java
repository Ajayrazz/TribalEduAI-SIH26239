package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.identity.RoleGrant;
import in.tribaleduai.api.identity.internal.IdentityDtos.GrantView;
import in.tribaleduai.api.identity.internal.IdentityDtos.MeView;
import in.tribaleduai.api.identity.internal.IdentityDtos.UserSummary;
import in.tribaleduai.api.identity.internal.UserRepository.UserRow;
import in.tribaleduai.api.reference.ReferenceLookup;
import in.tribaleduai.api.shared.web.ApiException;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class MeService {

    private final UserRepository users;
    private final ReferenceLookup reference;

    MeService(UserRepository users, ReferenceLookup reference) {
        this.users = users;
        this.reference = reference;
    }

    MeView view(UUID userId) {
        UserRow u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        return new MeView(u.id(), u.email(), u.status(), u.locale(), u.demo(), grants(u.id()));
    }

    UserSummary summary(UserRow u) {
        return new UserSummary(u.id(), u.email(), u.status(), u.demo(), u.createdAt(), u.lockedNow(), grants(u.id()));
    }

    List<GrantView> grants(UUID userId) {
        return users.grants(userId).stream().map(this::grantView).toList();
    }

    private GrantView grantView(RoleGrant g) {
        return new GrantView(g.grantId(), g.role(), g.scopeType(), g.scopeId(),
                reference.scopeName(g.scopeType().name(), g.scopeId()).orElse(null));
    }
}
