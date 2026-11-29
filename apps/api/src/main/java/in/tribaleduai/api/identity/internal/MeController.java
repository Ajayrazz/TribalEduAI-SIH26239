package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.identity.CurrentUser;
import in.tribaleduai.api.identity.internal.IdentityDtos.LocaleUpdate;
import in.tribaleduai.api.identity.internal.IdentityDtos.MeView;
import in.tribaleduai.api.shared.web.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in user's own account. There is deliberately no endpoint taking another user's id (IDOR-safe by design). */
@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "me", description = "Current user")
class MeController {

    private final MeService me;
    private final UserRepository users;

    MeController(MeService me, UserRepository users) {
        this.me = me;
        this.users = users;
    }

    @GetMapping
    @Operation(summary = "Current user and scoped roles")
    ApiResponse<MeView> get() {
        return ApiResponse.of(me.view(CurrentUser.require().id()));
    }

    @PatchMapping
    @Operation(summary = "Update preferences (language)")
    ApiResponse<MeView> update(@Valid @RequestBody LocaleUpdate body) {
        var user = CurrentUser.require();
        users.setLocale(user.id(), body.preferredLocale());
        return ApiResponse.of(me.view(user.id()));
    }
}
