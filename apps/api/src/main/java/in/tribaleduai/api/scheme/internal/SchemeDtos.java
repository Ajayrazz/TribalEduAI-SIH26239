package in.tribaleduai.api.scheme.internal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class SchemeDtos {

    private SchemeDtos() {}

    record CreateSchemeRequest(
            @NotBlank @Pattern(regexp = "^[A-Z0-9][A-Z0-9_-]{1,39}$", message = "Use capitals, digits, - or _.") String code,
            @NotBlank @Size(max = 200) String nameEn, @NotBlank @Size(max = 200) String nameHi,
            @NotBlank @Size(max = 4000) String descriptionEn, @NotBlank @Size(max = 4000) String descriptionHi,
            @NotBlank @Pattern(regexp = "SCHOLARSHIP|FELLOWSHIP") String category,
            @NotBlank @Pattern(regexp = "STATE|MINISTRY") String administeredBy,
            @NotBlank @Size(max = 200) String ownerDepartment) {}

    record CreateVersionRequest(@NotBlank @Pattern(regexp = "^20\\d{2}-\\d{2}$", message = "Use the format 2026-27.") String academicYear,
                                UUID copyFromVersionId) {}

    record UpdateVersionRequest(@NotNull @PositiveOrZero Long rowVersion, LocalDate opensOn, LocalDate closesOn,
                                @Size(max = 40) String sourceRef, @Size(max = 1000) String sourceUri, @Size(max = 64) String sourceChecksum,
                                @NotNull Map<String, Object> config, @NotNull Map<String, Object> formSchema,
                                @NotNull List<Object> documentRequirements, @NotNull List<Object> workflowStages,
                                @NotNull Map<String, Object> rules) {}

    /** {@code acknowledgeUnverifiedRules} is a Boolean so it may be omitted (Jackson 3 rejects missing primitives, DEF-021). */
    record ReviewRequest(@Size(max = 2000) String notes, Boolean acknowledgeUnverifiedRules) {
        boolean acknowledged() {
            return Boolean.TRUE.equals(acknowledgeUnverifiedRules);
        }
    }

    record Issue(String path, String message) {}

    record ValidationResult(boolean valid, List<Issue> issues) {}

    record VersionSummary(UUID id, String academicYear, int versionNo, String status, OffsetDateTime publishedAt) {}

    record SchemeSummary(UUID id, String code, String nameEn, String nameHi, String category, String administeredBy, boolean demo,
                         List<VersionSummary> versions) {}

    record Review(String action, String actorEmail, String notes, OffsetDateTime actedAt) {}

    record VersionView(UUID id, UUID schemeId, String schemeCode, String schemeNameEn, String schemeNameHi, String academicYear,
                       int versionNo, String status, LocalDate opensOn, LocalDate closesOn, String sourceRef, String sourceUri,
                       String sourceChecksum, Object config, Object formSchema, Object documentRequirements, Object workflowStages,
                       Object rules, String rulesHash, String contentHash, boolean demo, String createdByEmail, String submittedByEmail,
                       String approvedByEmail, OffsetDateTime submittedAt, OffsetDateTime publishedAt, OffsetDateTime retiredAt,
                       long rowVersion, int unverifiedRules, int unverifiedParams, List<Review> reviews, ValidationResult readiness) {}

    // ---- public catalogue ----
    record CatalogueItem(String schemeCode, String nameEn, String nameHi, String summaryEn, String summaryHi, String category,
                         String administeredBy, String academicYear, int versionNo, UUID versionId, LocalDate opensOn,
                         LocalDate closesOn, String availability, boolean demo, int unverifiedRules,
                         List<Criterion> criteria, Object benefit) {}

    /** Card summary of one eligibility rule (labels only; the full expression is in the detail view). */
    record Criterion(String id, String labelEn, String labelHi, String severity, String verification) {}

    record CatalogueDetail(CatalogueItem item, String descriptionEn, String descriptionHi, String ownerDepartment, Object config,
                           Object documentRequirements, Object workflowStages, Object rules, String sourceRef, String sourceUri,
                           String sourceChecksum, OffsetDateTime publishedAt, String contentHash, List<CatalogueItem> otherYears) {}
}
