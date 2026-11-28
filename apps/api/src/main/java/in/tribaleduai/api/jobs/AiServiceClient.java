package in.tribaleduai.api.jobs;

import in.tribaleduai.api.shared.config.AppProperties;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

/** REST client for the AI service (D-024). Contract: docs/api/ai-service.openapi.yaml. */
@Component
public class AiServiceClient {

    private final RestClient client;
    private final AppProperties props;
    private final ObjectMapper json;

    AiServiceClient(AppProperties props, ObjectMapper json) {
        this.props = props;
        this.json = json;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.aiService().connectTimeout());
        factory.setReadTimeout(props.aiService().readTimeout());
        this.client = RestClient.builder().baseUrl(props.aiService().baseUrl()).requestFactory(factory).build();
    }

    /** Submits a job; the AI service answers 202 and later calls back. Throws on any non-2xx response. */
    void submit(Job job) {
        Map<String, Object> body = Map.of(
                "jobId", job.id().toString(),
                "jobType", job.jobType(),
                "payload", json.readValue(job.payloadJson(), Map.class),
                "callbackUrl", props.api().callbackBaseUrl() + "/internal/ai/jobs/" + job.id() + "/result",
                "correlationId", job.correlationId() == null ? UUID.randomUUID().toString() : job.correlationId());
        client.post().uri("/v1/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Service-Token", props.aiService().token())
                .header("X-Trace-Id", String.valueOf(body.get("correlationId")))
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    /** Lightweight liveness probe used by the system status endpoint. */
    public boolean isHealthy() {
        try {
            return client.get().uri("/health").retrieve().toBodilessEntity().getStatusCode().is2xxSuccessful();
        } catch (RuntimeException e) {
            return false;
        }
    }
}
