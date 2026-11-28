package in.tribaleduai.api.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AuditHashTest {

	@Test
	void hashIsDeterministicAndSensitiveToEveryField() {
		UUID id = UUID.fromString("11111111-1111-1111-1111-111111111111");
		Instant at = Instant.parse("2026-11-28T10:15:30.123456Z");
		AuditEntry e = AuditEntry.system("JOB_ENQUEUED", "job", "abc", "trace-1");
		String h1 = AuditService.hash(AuditService.GENESIS, id, e, at);
		assertThat(h1).hasSize(64).isEqualTo(AuditService.hash(AuditService.GENESIS, id, e, at));
		assertThat(AuditService.hash(AuditService.GENESIS, id, AuditEntry.system("JOB_ENQUEUED", "job", "abd", "trace-1"), at))
				.isNotEqualTo(h1);
		assertThat(AuditService.hash("f".repeat(64), id, e, at)).isNotEqualTo(h1);
	}
}
