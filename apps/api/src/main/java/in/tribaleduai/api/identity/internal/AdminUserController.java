package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.identity.CurrentUser;
import in.tribaleduai.api.identity.UserProvisioning.GrantSpec;
import in.tribaleduai.api.identity.internal.IdentityDtos.CreateUserRequest;
import in.tribaleduai.api.identity.internal.IdentityDtos.GrantRequest;
import in.tribaleduai.api.identity.internal.IdentityDtos.UserSummary;
import in.tribaleduai.api.shared.web.ApiException;
import in.tribaleduai.api.shared.web.ApiResponse;
import in.tribaleduai.api.shared.web.ClientIp;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** User and role administration (SYSTEM_ADMIN only: enforced by URL rule and method security). */
@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('SYSTEM_ADMIN')")
@Tag(name = "admin-users", description = "Officer accounts and scoped role grants")
class AdminUserController {

    private final UserAdminService admin;
    private final UserRepository users;
    private final MeService me;
    private final ClientIp clientIp;

    AdminUserController(UserAdminService admin, UserRepository users, MeService me, ClientIp clientIp) {
        this.admin = admin;
        this.users = users;
        this.me = me;
        this.clientIp = clientIp;
    }

    @GetMapping
    @Operation(summary = "Search users by email fragment (max 50)")
    ApiResponse<List<UserSummary>> search(@RequestParam(defaultValue = "") String q) {
        if (q.length() > 100) {
            throw ApiException.badRequest("QUERY_TOO_LONG", "Search text is too long.");
        }
        return ApiResponse.of(users.search(q, 50).stream().map(me::summary).toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an officer account; a set-up code is emailed to the officer")
    ApiResponse<UserSummary> create(@Valid @RequestBody CreateUserRequest body, HttpServletRequest req) {
        UUID id = admin.createOfficer(CurrentUser.require().id(), body.email(), body.locale() == null ? "en" : body.locale(),
                body.roles().stream().map(AdminUserController::spec).toList(), clientIp.of(req));
        return ApiResponse.of(me.summary(users.findById(id).orElseThrow()));
    }

    @PostMapping("/{userId}/roles")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Grant a scoped role (revokes the user's sessions)")
    ApiResponse<UserSummary> grant(@PathVariable UUID userId, @Valid @RequestBody GrantRequest body, HttpServletRequest req) {
        admin.grant(CurrentUser.require().id(), userId, spec(body), clientIp.of(req));
        return ApiResponse.of(me.summary(users.findById(userId).orElseThrow()));
    }

    @DeleteMapping("/{userId}/roles/{grantId}")
    @Operation(summary = "Revoke a role grant (revokes the user's sessions)")
    ApiResponse<UserSummary> revoke(@PathVariable UUID userId, @PathVariable UUID grantId, HttpServletRequest req) {
        admin.revoke(CurrentUser.require().id(), userId, grantId, clientIp.of(req));
        return ApiResponse.of(me.summary(users.findById(userId).orElseThrow()));
    }

    @PostMapping("/{userId}/disable")
    @Operation(summary = "Disable an account (revokes its sessions)")
    ApiResponse<UserSummary> disable(@PathVariable UUID userId, HttpServletRequest req) {
        admin.setDisabled(CurrentUser.require().id(), userId, true, clientIp.of(req));
        return ApiResponse.of(me.summary(users.findById(userId).orElseThrow()));
    }

    @PostMapping("/{userId}/enable")
    @Operation(summary = "Re-enable an account")
    ApiResponse<UserSummary> enable(@PathVariable UUID userId, HttpServletRequest req) {
        admin.setDisabled(CurrentUser.require().id(), userId, false, clientIp.of(req));
        return ApiResponse.of(me.summary(users.findById(userId).orElseThrow()));
    }

    private static GrantSpec spec(GrantRequest r) {
        return new GrantSpec(r.role(), r.scopeType(), r.scopeId());
    }
}
