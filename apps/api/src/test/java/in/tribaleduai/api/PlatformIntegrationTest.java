package in.tribaleduai.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.tribaleduai.api.audit.AuditService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

class PlatformIntegrationTest extends IntegrationTestBase {

	@Autowired MockMvc mvc;
	@Autowired JdbcClient jdbc;
	@Autowired AuditService audit;

	@Test
	void statusEndpointReportsComponentsInStandardEnvelope() throws Exception {
		mvc.perform(get("/api/v1/system/status"))
				.andExpect(status().isOk())
				.andExpect(header().exists("X-Trace-Id"))
				.andExpect(jsonPath("$.data.service").value("tribaleduai-api"))
				.andExpect(jsonPath("$.data.demoMode").value(true))
				.andExpect(jsonPath("$.data.components.database.status").value("UP"))
				.andExpect(jsonPath("$.data.components.redis.status").value("UP"))
				// unreachable in this test context by design
				.andExpect(jsonPath("$.data.components.aiService.status").value("DOWN"))
				.andExpect(jsonPath("$.data.status").value("DEGRADED"))
				.andExpect(jsonPath("$.meta.traceId").exists());
	}

	@Test
	void wellFormedIncomingTraceIdIsPropagatedAndMalformedOneReplaced() throws Exception {
		mvc.perform(get("/api/v1/system/status").header("X-Trace-Id", "abc12345-trace"))
				.andExpect(header().string("X-Trace-Id", "abc12345-trace"))
				.andExpect(jsonPath("$.meta.traceId").value("abc12345-trace"));
		mvc.perform(get("/api/v1/system/status").header("X-Trace-Id", "<script>"))
				.andExpect(header().string("X-Trace-Id", matchesPattern("^[0-9a-f-]{36}$")));
	}

	@Test
	void protectedRoutesAreClosedByDefaultWithErrorEnvelope() throws Exception {
		mvc.perform(get("/api/v1/applications"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error.code").value("UNAUTHENTICATED"))
				.andExpect(jsonPath("$.error.traceId").exists());
	}

	@Test
	void stateChangingBrowserRequestsRequireCsrfToken() throws Exception {
		mvc.perform(post("/api/v1/system/ai-roundtrip")).andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/system/ai-roundtrip").with(csrf()))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.data.status").value("PENDING"));
	}

	@Test
	void internalEndpointsRejectMissingOrWrongServiceToken() throws Exception {
		String body = "{\"resultId\":\"result-0001\",\"status\":\"SUCCEEDED\"}";
		String path = "/internal/ai/jobs/00000000-0000-0000-0000-000000000000/result";
		mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isUnauthorized());
		mvc.perform(post(path).header("X-Service-Token", "wrong-token-xxxxxxxx").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isUnauthorized());
		mvc.perform(post(path).header("X-Service-Token", INTERNAL_TOKEN).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
	}

	@Test
	void auditLogIsAppendOnlyAndChainVerifies() {
		// row-level triggers only fire when rows exist, so make sure there is one
		audit.record(in.tribaleduai.api.audit.AuditEntry.system("TEST_EVENT", "test", "1", "trace-test"));
		assertThatThrownBy(() -> jdbc.sql("UPDATE audit_events SET action = 'TAMPERED'").update())
				.hasMessageContaining("append-only");
		assertThatThrownBy(() -> jdbc.sql("DELETE FROM audit_events").update())
				.hasMessageContaining("append-only");
		assertThat(audit.verifyChain()).isEqualTo(-1);
	}

	@Test
	void unknownRouteReturnsEnvelopeNotStackTrace() throws Exception {
		mvc.perform(get("/api/v1/system/does-not-exist"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
	}
}
