package in.tribaleduai.api.jobs;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * Body of {@code POST /internal/ai/jobs/{jobId}/result} sent by the AI service.
 * Contract: docs/api/ai-service.openapi.yaml ({@code JobResultCallback}).
 *
 * @param resultId unique per delivered result; used for idempotency
 * @param output   job-type specific output, e.g. the R§5.5 document result
 */
public record JobResultCallback(
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9-]{8,100}$") String resultId,
        @NotNull Outcome status,
        Map<String, Object> output,
        @Size(max = 1000) String error) {

    public enum Outcome { SUCCEEDED, FAILED }
}
