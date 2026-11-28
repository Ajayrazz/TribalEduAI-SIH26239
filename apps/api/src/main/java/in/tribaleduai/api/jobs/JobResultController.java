package in.tribaleduai.api.jobs;

import in.tribaleduai.api.shared.web.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Internal callback endpoint for the AI service. Requires the service token (see SecurityConfig). */
@RestController
@Tag(name = "internal-ai", description = "Service-to-service callbacks (never browser-reachable)")
class JobResultController {

    private final JobService jobs;

    JobResultController(JobService jobs) {
        this.jobs = jobs;
    }

    @PostMapping("/internal/ai/jobs/{jobId}/result")
    @Operation(summary = "Receive an AI job result (idempotent on resultId)")
    ApiResponse<Map<String, Object>> receive(@PathVariable UUID jobId, @Valid @RequestBody JobResultCallback body) {
        boolean applied = jobs.acceptResult(jobId, body);
        return ApiResponse.of(Map.of("jobId", jobId, "applied", applied));
    }
}
