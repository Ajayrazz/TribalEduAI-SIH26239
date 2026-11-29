package in.tribaleduai.api.reference.internal;

import in.tribaleduai.api.reference.ReferenceLookup.DistrictRef;
import in.tribaleduai.api.reference.ReferenceLookup.InstitutionRef;
import in.tribaleduai.api.reference.ReferenceLookup.StateRef;
import in.tribaleduai.api.shared.web.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public, read-only reference data used by profile and application forms. Contains no personal data. */
@RestController
@RequestMapping("/api/v1/reference")
@Tag(name = "reference", description = "States, districts and institutions")
class ReferenceController {

    private final ReferenceRepository repo;

    ReferenceController(ReferenceRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/states")
    @Operation(summary = "List states")
    ApiResponse<List<StateRef>> states() {
        return ApiResponse.of(repo.states());
    }

    @GetMapping("/states/{stateId}/districts")
    @Operation(summary = "List districts of a state")
    ApiResponse<List<DistrictRef>> districts(@PathVariable UUID stateId) {
        return ApiResponse.of(repo.districts(stateId));
    }

    @GetMapping("/institutions/{institutionId}")
    @Operation(summary = "Get one institution (with its district and state)")
    ApiResponse<InstitutionRef> institution(@PathVariable UUID institutionId) {
        return ApiResponse.of(repo.institution(institutionId).orElseThrow(() -> in.tribaleduai.api.shared.web.ApiException.notFound("Institution")));
    }

    @GetMapping("/districts/{districtId}/institutions")
    @Operation(summary = "List institutions in a district")
    ApiResponse<List<InstitutionRef>> institutions(@PathVariable UUID districtId) {
        return ApiResponse.of(repo.institutions(districtId));
    }
}
