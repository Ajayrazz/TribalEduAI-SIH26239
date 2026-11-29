package in.tribaleduai.api.applicant.internal;

import in.tribaleduai.api.applicant.internal.ProfileDtos.HistoryEntry;
import in.tribaleduai.api.applicant.internal.ProfileDtos.ProfileUpdate;
import in.tribaleduai.api.applicant.internal.ProfileDtos.ProfileView;
import in.tribaleduai.api.identity.CurrentUser;
import in.tribaleduai.api.shared.web.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The applicant's own profile. No endpoint accepts a profile or user id, so one applicant cannot address another's data (FR-AUTH-02). */
@RestController
@RequestMapping("/api/v1/me/profile")
@PreAuthorize("hasRole('APPLICANT')")
@Tag(name = "applicant-profile", description = "Applicant profile")
class ProfileController {

    private final ProfileService profiles;

    ProfileController(ProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping
    @Operation(summary = "Get my profile (created empty on first access) with completeness")
    ApiResponse<ProfileView> get() {
        return ApiResponse.of(profiles.get(CurrentUser.require()));
    }

    @PutMapping
    @Operation(summary = "Replace my profile (optimistic locking via rowVersion)")
    ApiResponse<ProfileView> put(@Valid @RequestBody ProfileUpdate body) {
        return ApiResponse.of(profiles.update(CurrentUser.require(), body));
    }

    @GetMapping("/history")
    @Operation(summary = "Which fields changed, when and by whom (values are not stored)")
    ApiResponse<List<HistoryEntry>> history() {
        return ApiResponse.of(profiles.history(CurrentUser.require()));
    }
}
