package in.tribaleduai.api.shared.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Central, typed application configuration bound from {@code tribaleduai.*} (environment-driven, NFR-PORT-01). */
@ConfigurationProperties(prefix = "tribaleduai")
public record AppProperties(
        String environment,
        boolean demoMode,
        Diagnostics diagnostics,
        Security security,
        AiService aiService,
        Api api,
        Jobs jobs,
        ObjectStorage objectStorage) {

    public record Diagnostics(boolean enabled) {}

    public record Security(String internalToken) {}

    public record AiService(String baseUrl, String token, Duration connectTimeout, Duration readTimeout) {}

    public record Api(String callbackBaseUrl) {}

    public record Jobs(Duration dispatchInterval, int batchSize, int maxAttempts, Duration dispatchTimeout) {}

    public record ObjectStorage(
            String endpoint,
            String region,
            String bucket,
            String accessKey,
            String secretKey,
            boolean createBucketOnStartup) {}
}
