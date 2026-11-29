package in.tribaleduai.api.applicant.internal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

final class ProfileDtos {

    private ProfileDtos() {}

    /**
     * Full replacement of the editable profile (PUT). Explicit allow-list: there is no field for a full bank account
     * number or an Aadhaar number (Conflict 3, C-10), so such data can never be stored through this API.
     */
    record ProfileUpdate(
            @NotNull @PositiveOrZero Long rowVersion,
            @Size(max = 150) @Pattern(regexp = "^[\\p{L} .'\\-]*$", message = "Use letters, spaces, . ' - only.") String fullName,
            @Past LocalDate dateOfBirth,
            @Pattern(regexp = "FEMALE|MALE|TRANSGENDER|PREFER_NOT_TO_SAY") String gender,
            @Pattern(regexp = "^[6-9][0-9]{9}$", message = "Enter a 10-digit Indian mobile number.") String mobile,
            @Size(max = 300) String addressLine,
            @Pattern(regexp = "^[1-9][0-9]{5}$", message = "Enter a 6-digit PIN code.") String pinCode,
            UUID stateId,
            UUID districtId,
            @Size(max = 120) String stCommunity,
            Boolean isPvtg,
            Boolean hasDisability,
            UUID institutionId,
            @Pattern(regexp = "CLASS_XI_XII|ITI_VOCATIONAL|DIPLOMA|UG|PG|MPHIL|PHD") String courseLevel,
            @Size(max = 150) String courseName,
            @Min(1) @Max(7) Integer currentYearOfStudy,
            @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal lastExamPercentage,
            @PositiveOrZero @Max(10_000_000_000L) Long annualFamilyIncomeRupees,
            @Pattern(regexp = "^[A-Z]{4}0[A-Z0-9]{6}$", message = "Enter a valid 11-character IFSC.") String bankIfsc,
            @Pattern(regexp = "^[0-9]{4}$", message = "Enter only the last 4 digits of the account number.") String bankAccountLast4,
            Boolean bankHolderIsApplicant,
            Boolean aadhaarSeededDeclared) {}

    record ProfileView(
            UUID id, long rowVersion, String email, boolean demo,
            String fullName, LocalDate dateOfBirth, String gender, String mobile, String addressLine, String pinCode,
            UUID stateId, String stateName, UUID districtId, String districtName,
            String stCommunity, Boolean isPvtg, Boolean hasDisability,
            UUID institutionId, String institutionName, String courseLevel, String courseName, Integer currentYearOfStudy,
            BigDecimal lastExamPercentage, Long annualFamilyIncomeRupees,
            String bankIfsc, String bankAccountMasked, Boolean bankHolderIsApplicant, Boolean aadhaarSeededDeclared,
            int completenessPercent, List<String> missingFields, OffsetDateTime updatedAt) {}

    record HistoryEntry(long rowVersion, List<String> changedFields, boolean changedBySelf, OffsetDateTime changedAt) {}
}
