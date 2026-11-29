package in.tribaleduai.api;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import in.tribaleduai.api.support.CapturingEmailSender;
import org.springframework.test.context.TestPropertySource;

/**
 * Shared Spring context for integration tests (one set of containers per test run).
 * The AI service and object storage are deliberately unreachable here; their happy paths are covered by
 * the docker-compose round-trip check (scripts/smoke-test.sh).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, CapturingEmailSender.Config.class})
@TestPropertySource(properties = {
		"tribaleduai.object-storage.create-bucket-on-startup=false",
		"tribaleduai.object-storage.endpoint=http://127.0.0.1:1",
		"tribaleduai.ai-service.base-url=http://127.0.0.1:1",
		"tribaleduai.ai-service.connect-timeout=200ms",
		"tribaleduai.jobs.dispatch-interval=1h",
		"tribaleduai.security.internal-token=test_internal_token_123456",
		"tribaleduai.diagnostics.enabled=true",
		"tribaleduai.demo.seed=false",
})
public abstract class IntegrationTestBase {

	public static final String INTERNAL_TOKEN = "test_internal_token_123456";
}
