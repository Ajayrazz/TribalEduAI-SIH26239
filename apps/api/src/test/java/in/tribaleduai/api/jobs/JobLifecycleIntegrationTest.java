package in.tribaleduai.api.jobs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.tribaleduai.api.IntegrationTestBase;
import in.tribaleduai.api.audit.AuditService;
import in.tribaleduai.api.jobs.Job.JobStatus;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

class JobLifecycleIntegrationTest extends IntegrationTestBase {

	@Autowired MockMvc mvc;
	@Autowired JobService jobs;
	@Autowired JobRepository repo;
	@Autowired JobDispatcher dispatcher;
	@Autowired JdbcClient jdbc;
	@Autowired AuditService audit;

	@Test
	void callbackCompletesJobIdempotentlyAndIsAudited() throws Exception {
		UUID id = jobs.enqueue(Job.Types.PING, Map.of("message", "ping"));
		String body = "{\"resultId\":\"res-" + id + "\",\"status\":\"SUCCEEDED\",\"output\":{\"pong\":true}}";
		String path = "/internal/ai/jobs/" + id + "/result";

		mvc.perform(post(path).header("X-Service-Token", INTERNAL_TOKEN).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.applied").value(true));
		// duplicate delivery of the same result: acknowledged, no effect
		mvc.perform(post(path).header("X-Service-Token", INTERNAL_TOKEN).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.applied").value(false));
		// a different result for an already-completed job is a conflict
		mvc.perform(post(path).header("X-Service-Token", INTERNAL_TOKEN).contentType(MediaType.APPLICATION_JSON)
						.content(body.replace("res-", "other-")))
				.andExpect(status().isConflict());

		Job job = jobs.find(id).orElseThrow();
		assertThat(job.status()).isEqualTo(JobStatus.SUCCEEDED);
		assertThat(job.resultJson()).contains("pong");
		Integer audited = jdbc.sql("SELECT count(*) FROM audit_events WHERE resource_id = ? AND action = 'AI_JOB_RESULT_RECEIVED'")
				.param(id.toString()).query(Integer.class).single();
		assertThat(audited).isEqualTo(1);
		assertThat(audit.verifyChain()).isEqualTo(-1);
	}

	@Test
	void failedDispatchIsRetriedWithBackoffThenDeadLettered() {
		UUID id = jobs.enqueue(Job.Types.PING, Map.of("message", "ping"));
		jdbc.sql("UPDATE jobs SET max_attempts = 2 WHERE id = ?").param(id).update();

		dispatcher.tick(); // AI service unreachable in tests
		Job afterFirst = jobs.find(id).orElseThrow();
		assertThat(afterFirst.status()).isEqualTo(JobStatus.PENDING);
		assertThat(afterFirst.attempts()).isEqualTo(1);
		assertThat(afterFirst.lastError()).isNotBlank();

		jdbc.sql("UPDATE jobs SET next_attempt_at = now() WHERE id = ?").param(id).update();
		dispatcher.tick();
		assertThat(jobs.find(id).orElseThrow().status()).isEqualTo(JobStatus.DEAD);
	}

	@Test
	void staleDispatchedJobsAreRequeued() {
		UUID id = jobs.enqueue(Job.Types.PING, Map.of());
		jdbc.sql("UPDATE jobs SET status = 'DISPATCHED', attempts = 1, updated_at = now() - interval '10 minutes' WHERE id = ?")
				.param(id).update();
		assertThat(repo.requeueStale(Duration.ofMinutes(2))).isGreaterThanOrEqualTo(1);
		assertThat(jobs.find(id).orElseThrow().status()).isEqualTo(JobStatus.PENDING);
	}
}
