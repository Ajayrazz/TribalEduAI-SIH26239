package in.tribaleduai.api.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI metadata. The server URL is fixed (relative) so the generated document is identical on every machine;
 * CI compares it with the committed contract docs/api/openapi.json (contract-first, D-027).
 */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI tribalEduAiOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("TribalEduAI Core API")
                        .version("v1")
                        .description("Core backend of TribalEduAI (SIH 2026, SIH26239). Prototype — DEMO data only."))
                .servers(List.of(new Server().url("/").description("Same origin")));
    }
}
