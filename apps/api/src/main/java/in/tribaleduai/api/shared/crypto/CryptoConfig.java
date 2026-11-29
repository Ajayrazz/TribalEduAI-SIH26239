package in.tribaleduai.api.shared.crypto;

import in.tribaleduai.api.shared.config.AppProperties;
import java.util.Base64;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Builds the field encryptor and keyed hasher from configured keys; refuses the local-dev defaults in production. */
@Configuration
public class CryptoConfig {

    static final String DEV_PII_KEY = "bG9jYWwtZGV2LW9ubHktcGlpLWtleS0zMmJ5dGVzISE="; // gitleaks:allow (public local-dev default, refused in production)
    static final String DEV_HMAC_KEY = "bG9jYWwtZGV2LW9ubHktaG1hYy1rZXktMzJieXRlcyE="; // gitleaks:allow (public local-dev default, refused in production)

    @Bean
    FieldEncryptor fieldEncryptor(AppProperties props) {
        return new FieldEncryptor(key(props.security().piiEncryptionKey(), DEV_PII_KEY, "PII_ENCRYPTION_KEY", props));
    }

    @Bean
    KeyedHasher keyedHasher(AppProperties props) {
        return new KeyedHasher(key(props.security().hmacKey(), DEV_HMAC_KEY, "HMAC_KEY", props));
    }

    private static byte[] key(String b64, String devDefault, String envName, AppProperties props) {
        if (b64 == null || b64.isBlank()) {
            throw new IllegalStateException(envName + " must be set");
        }
        if (props.isProduction() && b64.equals(devDefault)) {
            throw new IllegalStateException(envName + " uses the local-development default; set a real key for production");
        }
        byte[] key = Base64.getDecoder().decode(b64);
        if (key.length != 32) {
            throw new IllegalStateException(envName + " must be 32 bytes (base64-encoded)");
        }
        return key;
    }
}
