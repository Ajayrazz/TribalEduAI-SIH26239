package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.shared.config.AppProperties;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Length-based policy in the spirit of NIST SP 800-63B: minimum length, maximum 128, no obvious or email-derived passwords. */
@Component
class PasswordPolicy {

    private static final Set<String> COMMON = Set.of(
            "password", "password1", "password123", "1234567890", "12345678910", "qwertyuiop", "iloveyou123",
            "welcome123", "admin12345", "tribaleduai", "scholarship", "india12345", "abcdefghij", "0123456789");
    private final int minLength;

    PasswordPolicy(AppProperties props) {
        this.minLength = props.auth().passwordMinLength();
    }

    /** @return an error message key if the password is unacceptable. */
    Optional<String> violation(String password, String email) {
        if (password == null || password.length() < minLength) {
            return Optional.of("Use at least " + minLength + " characters.");
        }
        if (password.length() > 128) {
            return Optional.of("Use at most 128 characters.");
        }
        String lower = password.toLowerCase(Locale.ROOT);
        if (COMMON.contains(lower) || lower.chars().distinct().count() < 4) {
            return Optional.of("This password is too easy to guess.");
        }
        if (email != null) {
            String local = email.split("@")[0].toLowerCase(Locale.ROOT);
            if (local.length() >= 4 && lower.contains(local)) {
                return Optional.of("Do not use your email address in the password.");
            }
        }
        return Optional.empty();
    }
}
