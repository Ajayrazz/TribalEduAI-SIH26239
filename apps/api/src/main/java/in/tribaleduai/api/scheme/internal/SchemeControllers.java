package in.tribaleduai.api.scheme.internal;

import in.tribaleduai.api.identity.CurrentUser;
import in.tribaleduai.api.scheme.internal.SchemeDtos.CatalogueDetail;
import in.tribaleduai.api.scheme.internal.SchemeDtos.CatalogueItem;
import in.tribaleduai.api.scheme.internal.SchemeDtos.CreateSchemeRequest;
import in.tribaleduai.api.scheme.internal.SchemeDtos.CreateVersionRequest;
import in.tribaleduai.api.scheme.internal.SchemeDtos.ReviewRequest;
import in.tribaleduai.api.scheme.internal.SchemeDtos.SchemeSummary;
import in.tribaleduai.api.scheme.internal.SchemeDtos.UpdateVersionRequest;
import in.tribaleduai.api.scheme.internal.SchemeDtos.ValidationResult;
import in.tribaleduai.api.scheme.internal.SchemeDtos.VersionView;
import in.tribaleduai.api.shared.web.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

final class SchemeControllers {

    private SchemeControllers() {}

    /** Public catalogue (no sign-in): published versions only. */
    @RestController
    @RequestMapping("/api/v1/schemes")
    @Tag(name = "schemes", description = "Public scheme catalogue")
    static class CatalogueController {
        private final CatalogueService catalogue;

        CatalogueController(CatalogueService catalogue) {
            this.catalogue = catalogue;
        }

        @GetMapping
        @Operation(summary = "List published schemes (filters: academic year, category, availability OPEN/UPCOMING/CLOSED, text)")
        ApiResponse<List<CatalogueItem>> list(@RequestParam(required = false) String year, @RequestParam(required = false) String category,
                                              @RequestParam(required = false) String availability, @RequestParam(required = false) String q) {
            return ApiResponse.of(catalogue.list(year, category, availability, q));
        }

        @GetMapping("/{code}")
        @Operation(summary = "Scheme detail: eligibility rules with sources, documents, stages, benefits, dates (latest published year unless given)")
        ApiResponse<CatalogueDetail> detail(@PathVariable String code, @RequestParam(required = false) String year) {
            return ApiResponse.of(catalogue.detail(code, year));
        }
    }

    /** Scheme configuration (SCHEME_ADMIN only). */
    @RestController
    @RequestMapping("/api/v1/admin")
    @PreAuthorize("hasRole('SCHEME_ADMIN')")
    @Tag(name = "admin-schemes", description = "Scheme configuration and dual-approval publishing")
    static class AdminSchemeController {
        private final SchemeAdminService admin;

        AdminSchemeController(SchemeAdminService admin) {
            this.admin = admin;
        }

        @GetMapping("/schemes")
        @Operation(summary = "All schemes with their versions")
        ApiResponse<List<SchemeSummary>> list() {
            return ApiResponse.of(admin.list());
        }

        @PostMapping("/schemes")
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Create a scheme (DEMO-labelled)")
        ApiResponse<Map<String, UUID>> create(@Valid @RequestBody CreateSchemeRequest body) {
            return ApiResponse.of(Map.of("id", admin.createScheme(CurrentUser.require().id(), body)));
        }

        @PostMapping("/schemes/{schemeId}/versions")
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Create a DRAFT version for an academic year (optionally copied from an earlier version)")
        ApiResponse<VersionView> createVersion(@PathVariable UUID schemeId, @Valid @RequestBody CreateVersionRequest body) {
            return ApiResponse.of(admin.view(admin.createVersion(CurrentUser.require().id(), schemeId, body.academicYear(), body.copyFromVersionId())));
        }

        @GetMapping("/scheme-versions/{id}")
        @Operation(summary = "Version detail with readiness check and review trail")
        ApiResponse<VersionView> get(@PathVariable UUID id) {
            return ApiResponse.of(admin.view(id));
        }

        @PutMapping("/scheme-versions/{id}")
        @Operation(summary = "Replace a DRAFT's content (structural validation; rowVersion required)")
        ApiResponse<VersionView> update(@PathVariable UUID id, @Valid @RequestBody UpdateVersionRequest body) {
            return ApiResponse.of(admin.updateDraft(CurrentUser.require().id(), id, body));
        }

        @PostMapping("/scheme-versions/{id}/validate")
        @Operation(summary = "Full readiness check (what submission requires)")
        ApiResponse<ValidationResult> validate(@PathVariable UUID id) {
            return ApiResponse.of(admin.validate(id));
        }

        @PostMapping("/scheme-versions/{id}/submit")
        @Operation(summary = "Submit a valid DRAFT for second-person review")
        ApiResponse<VersionView> submit(@PathVariable UUID id) {
            admin.submit(id, CurrentUser.require().id());
            return ApiResponse.of(admin.view(id));
        }

        @PostMapping("/scheme-versions/{id}/return")
        @Operation(summary = "Return to DRAFT with notes (reviewer must be a different person)")
        ApiResponse<VersionView> returnToDraft(@PathVariable UUID id, @Valid @RequestBody ReviewRequest body) {
            admin.returnToDraft(CurrentUser.require().id(), id, body.notes());
            return ApiResponse.of(admin.view(id));
        }

        @PostMapping("/scheme-versions/{id}/approve")
        @Operation(summary = "Second-person approval: publishes the version and retires the previous one for the same year")
        ApiResponse<VersionView> approve(@PathVariable UUID id, @Valid @RequestBody ReviewRequest body) {
            admin.approveAndPublish(CurrentUser.require().id(), id, body.notes(), body.acknowledged());
            return ApiResponse.of(admin.view(id));
        }

        @PostMapping("/scheme-versions/{id}/retire")
        @Operation(summary = "Retire a published version (it stays readable and pinned to existing applications)")
        ApiResponse<VersionView> retire(@PathVariable UUID id, @Valid @RequestBody ReviewRequest body) {
            admin.retire(CurrentUser.require().id(), id, body.notes());
            return ApiResponse.of(admin.view(id));
        }
    }
}
