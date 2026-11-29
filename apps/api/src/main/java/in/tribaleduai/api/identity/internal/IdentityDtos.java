package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.identity.Role;
import in.tribaleduai.api.identity.ScopeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Request/response DTOs (explicit allow-lists: unknown or extra fields are never bound to entities, R§7.7). */
final class IdentityDtos {

    private IdentityDtos() {}

    record RegisterRequest(@NotBlank @Email @Size(max = 254) String email,
                           @NotBlank @Size(max = 128) String password,
                           @Pattern(regexp = "en|hi") String locale) {}

    record VerifyEmailRequest(@NotBlank @Email @Size(max = 254) String email,
                              @NotBlank @Pattern(regexp = "\\d{6}", message = "Enter the 6-digit code.") String code) {}

    record EmailRequest(@NotBlank @Email @Size(max = 254) String email) {}

    record LoginRequest(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 128) String password) {}

    record ResetConfirmRequest(@NotBlank @Email @Size(max = 254) String email,
                               @NotBlank @Pattern(regexp = "\\d{6}", message = "Enter the 6-digit code.") String code,
                               @NotBlank @Size(max = 128) String newPassword) {}

    record LocaleUpdate(@NotBlank @Pattern(regexp = "en|hi") String preferredLocale) {}

    record GrantView(UUID grantId, Role role, ScopeType scopeType, UUID scopeId, String scopeName) {}

    record MeView(UUID id, String email, String status, String preferredLocale, boolean demo, List<GrantView> roles) {}

    record GrantRequest(@NotNull Role role, @NotNull ScopeType scopeType, UUID scopeId) {}

    record CreateUserRequest(@NotBlank @Email @Size(max = 254) String email,
                             @Pattern(regexp = "en|hi") String locale,
                             @NotEmpty @Size(max = 10) List<@Valid GrantRequest> roles) {}

    record UserSummary(UUID id, String email, String status, boolean demo, OffsetDateTime createdAt,
                       boolean locked, List<GrantView> roles) {}

    record Message(String message) {}
}
