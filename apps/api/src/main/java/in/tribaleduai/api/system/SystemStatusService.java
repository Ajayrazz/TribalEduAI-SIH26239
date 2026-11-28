package in.tribaleduai.api.system;

import in.tribaleduai.api.jobs.AiServiceClient;
import in.tribaleduai.api.shared.config.AppProperties;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Aggregated platform status for the health page (Phase 1 round-trip check). Only reports UP/DOWN and latency,
 * never hostnames, credentials or error details (R§7.7).
 */
@Service
class SystemStatusService {

    private static final long CHECK_TIMEOUT_MS = 3000;

    private final JdbcClient jdbc;
    private final RedisConnectionFactory redis;
    private final S3Client s3;
    private final AiServiceClient ai;
    private final AppProperties props;
    private final String version;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    SystemStatusService(JdbcClient jdbc, RedisConnectionFactory redis, S3Client s3, AiServiceClient ai,
                        AppProperties props, ObjectProvider<BuildProperties> build) {
        this.jdbc = jdbc;
        this.redis = redis;
        this.s3 = s3;
        this.ai = ai;
        this.props = props;
        BuildProperties bp = build.getIfAvailable();
        this.version = bp != null ? bp.getVersion() : "dev";
    }

    SystemStatus status() {
        Map<String, CompletableFuture<ComponentStatus>> checks = new LinkedHashMap<>();
        checks.put("database", check(() -> jdbc.sql("SELECT 1").query(Integer.class).single() == 1));
        checks.put("redis", check(() -> {
            try (var c = redis.getConnection()) {
                return "PONG".equalsIgnoreCase(c.ping());
            }
        }));
        checks.put("objectStorage", check(() -> {
            s3.headBucket(b -> b.bucket(props.objectStorage().bucket()));
            return true;
        }));
        checks.put("aiService", check(ai::isHealthy));

        Map<String, ComponentStatus> components = new LinkedHashMap<>();
        checks.forEach((name, f) -> components.put(name, f.join()));
        boolean allUp = components.values().stream().allMatch(c -> c.status().equals("UP"));
        return new SystemStatus("tribaleduai-api", version, props.environment(), props.demoMode(),
                allUp ? "UP" : "DEGRADED", components, Instant.now());
    }

    private CompletableFuture<ComponentStatus> check(BooleanSupplier probe) {
        return CompletableFuture.supplyAsync(() -> {
                    long start = System.nanoTime();
                    boolean up;
                    try {
                        up = probe.getAsBoolean();
                    } catch (RuntimeException e) {
                        up = false;
                    }
                    return new ComponentStatus(up ? "UP" : "DOWN", (System.nanoTime() - start) / 1_000_000);
                }, executor)
                .completeOnTimeout(new ComponentStatus("DOWN", CHECK_TIMEOUT_MS), CHECK_TIMEOUT_MS, TimeUnit.MILLISECONDS);
    }

    record ComponentStatus(String status, long latencyMs) {}

    record SystemStatus(String service, String version, String environment, boolean demoMode, String status,
                        Map<String, ComponentStatus> components, Instant checkedAt) {}
}
