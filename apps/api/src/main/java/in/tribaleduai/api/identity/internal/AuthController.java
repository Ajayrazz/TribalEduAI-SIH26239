package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.identity.internal.IdentityDtos.EmailRequest;
import in.tribaleduai.api.identity.internal.IdentityDtos.LoginRequest;
import in.tribaleduai.api.identity.internal.IdentityDtos.MeView;
import in.tribaleduai.api.identity.internal.IdentityDtos.Message;
import in.tribaleduai.api.identity.internal.IdentityDtos.RegisterRequest;
import in.tribaleduai.api.identity.internal.IdentityDtos.ResetConfirmRequest;
import in.tribaleduai.api.identity.internal.IdentityDtos.VerifyEmailRequest;
import in.tribaleduai.api.shared.web.ApiResponse;
import in.tribaleduai.api.shared.web.ClientIp;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Public authentication endpoints. All are CSRF-protected; logout is POST /api/v1/auth/logout (Spring Security). */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "auth", description = "Registration, email OTP, login, password reset")
class AuthController {

    static final String SENT = "If the details are valid, we have sent an email with further instructions.";
    private final AuthService auth;
    private final MeService me;
    private final ClientIp clientIp;

    AuthController(AuthService auth, MeService me, ClientIp clientIp) {
        this.auth = auth;
        this.me = me;
        this.clientIp = clientIp;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Register an applicant account; a verification code is emailed (same response if the email exists)")
    ApiResponse<Message> register(@Valid @RequestBody RegisterRequest body, HttpServletRequest req) {
        auth.register(body.email(), body.password(), body.locale() == null ? "en" : body.locale(), clientIp.of(req));
        return ApiResponse.of(new Message(SENT));
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Verify the email with the 6-digit code")
    ApiResponse<Message> verify(@Valid @RequestBody VerifyEmailRequest body, HttpServletRequest req) {
        auth.verifyEmail(body.email(), body.code(), clientIp.of(req));
        return ApiResponse.of(new Message("Email verified. You can now sign in."));
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Resend the verification code (cooldown and hourly limit apply)")
    ApiResponse<Message> resend(@Valid @RequestBody EmailRequest body, HttpServletRequest req) {
        auth.resendVerification(body.email(), clientIp.of(req));
        return ApiResponse.of(new Message(SENT));
    }

    @PostMapping("/login")
    @Operation(summary = "Sign in; creates a server-side session (HttpOnly cookie)")
    ApiResponse<MeView> login(@Valid @RequestBody LoginRequest body, HttpServletRequest req, HttpServletResponse res) {
        var principal = auth.login(body.email(), body.password(), clientIp.of(req), req, res);
        return ApiResponse.of(me.view(principal.id()));
    }

    @PostMapping("/password-reset/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Email a password reset code (same response for unknown emails)")
    ApiResponse<Message> requestReset(@Valid @RequestBody EmailRequest body, HttpServletRequest req) {
        auth.requestPasswordReset(body.email(), clientIp.of(req));
        return ApiResponse.of(new Message(SENT));
    }

    @PostMapping("/password-reset/confirm")
    @Operation(summary = "Set a new password with the emailed code; signs the user out everywhere")
    ApiResponse<Message> confirmReset(@Valid @RequestBody ResetConfirmRequest body, HttpServletRequest req) {
        auth.confirmPasswordReset(body.email(), body.code(), body.newPassword(), clientIp.of(req));
        return ApiResponse.of(new Message("Password updated. Please sign in."));
    }
}
