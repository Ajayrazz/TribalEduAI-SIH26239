package in.tribaleduai.api.system;

import in.tribaleduai.api.jobs.Job;
import in.tribaleduai.api.jobs.JobService;
import in.tribaleduai.api.shared.config.AppProperties;
import in.tribaleduai.api.shared.ratelimit.RateLimiter;
import in.tribaleduai.api.shared.web.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import in.tribaleduai.api.shared.web.ApiException;
import in.tribaleduai.api.shared.web.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

/** Public platform status plus a local-only diagnostic that proves the API → AI service → API round trip. */
@RestController
@RequestMapping("/api/v1/system")
@Tag(name = "system", description = "Platform status and diagnostics")
class SystemController {

    private final SystemStatusService status;
    private final JobService jobs;
    private final AppProperties props;
    private final ObjectMapper json;
    private final RateLimiter rateLimiter;
    private final ClientIp clientIp;

    SystemController(SystemStatusService status, JobService jobs, AppProperties props, ObjectMapper json,
                     RateLimiter rateLimiter, ClientIp clientIp) {
        this.status = status;
        this.jobs = jobs;
        this.props = props;
        this.json = json;
        this.rateLimiter = rateLimiter;
        this.clientIp = clientIp;
    }

    @GetMapping("/status")
    @Operation(summary = "Aggregated component status")
    ApiResponse<SystemStatusService.SystemStatus> getStatus() {
        return ApiResponse.of(status.status());
    }

    @PostMapping("/ai-roundtrip")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Diagnostics: enqueue a PING job for the AI service (disabled in production)")
    ApiResponse<RoundTrip> startRoundTrip(HttpServletRequest req) {
        requireDiagnostics();
        rateLimiter.check("diagnostics-ip", clientIp.of(req), 10, Duration.ofMinutes(1)); // TD-01
        UUID id = jobs.enqueue(Job.Types.PING, Map.of("message", "ping"));
        return ApiResponse.of(new RoundTrip(id, "PENDING", 0, null, null, null));
    }

    @GetMapping("/ai-roundtrip/{jobId}")
    @Operation(summary = "Diagnostics: poll a PING job")
    ApiResponse<RoundTrip> getRoundTrip(@PathVariable UUID jobId) {
        requireDiagnostics();
        Job job = jobs.find(jobId)
                .filter(j -> Job.Types.PING.equals(j.jobType()))
                .orElseThrow(() -> ApiException.notFound("Round-trip job"));
        Object result = job.resultJson() == null ? null : json.readValue(job.resultJson(), Map.class);
        return ApiResponse.of(new RoundTrip(job.id(), job.status().name(), job.attempts(), result, job.lastError(), job.completedAt()));
    }

    private void requireDiagnostics() {
        if (!props.diagnostics().enabled()) {
            throw ApiException.notFound("Resource");
        }
    }

    record RoundTrip(UUID jobId, String status, int attempts, Object result, String lastError, OffsetDateTime completedAt) {}
}
