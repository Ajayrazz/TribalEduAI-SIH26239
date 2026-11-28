package in.tribaleduai.api.jobs;

import in.tribaleduai.api.jobs.Job.JobStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL access for the {@code jobs} outbox table. Claiming uses {@code FOR UPDATE SKIP LOCKED} so replicas never double-dispatch. */
@Repository
class JobRepository {

    private static final String COLUMNS = """
            id, job_type, status, payload::text AS payload, result::text AS result, attempts, max_attempts,
            last_error, correlation_id, created_at, completed_at""";

    private final JdbcClient jdbc;

    JobRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    UUID insert(String jobType, String payloadJson, int maxAttempts, String correlationId) {
        return jdbc.sql("""
                INSERT INTO jobs (job_type, payload, max_attempts, correlation_id)
                VALUES (:type, CAST(:payload AS jsonb), :max, :cid) RETURNING id
                """)
                .param("type", jobType).param("payload", payloadJson).param("max", maxAttempts).param("cid", correlationId)
                .query(UUID.class).single();
    }

    Optional<Job> findById(UUID id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM jobs WHERE id = :id").param("id", id).query(JobRepository::map).optional();
    }

    /** Atomically moves up to {@code limit} due PENDING jobs to DISPATCHING and returns them. */
    List<Job> claimDue(int limit) {
        return jdbc.sql("""
                UPDATE jobs SET status = 'DISPATCHING', attempts = attempts + 1, updated_at = now()
                WHERE id IN (
                    SELECT id FROM jobs WHERE status = 'PENDING' AND next_attempt_at <= now()
                    ORDER BY next_attempt_at LIMIT :limit FOR UPDATE SKIP LOCKED)
                RETURNING\s""" + COLUMNS)
                .param("limit", limit).query(JobRepository::map).list();
    }

    void markDispatched(UUID id) {
        // Guarded: a fast callback may already have completed the job.
        jdbc.sql("""
                UPDATE jobs SET status = 'DISPATCHED', dispatched_at = now(), updated_at = now()
                WHERE id = :id AND status = 'DISPATCHING'
                """).param("id", id).update();
    }

    /** Schedules a retry with exponential backoff, or marks the job DEAD when attempts are exhausted. */
    void markDispatchFailed(UUID id, int attempts, int maxAttempts, String error) {
        boolean dead = attempts >= maxAttempts;
        long backoffSeconds = Math.min(300, (long) Math.pow(2, attempts));
        jdbc.sql("""
                UPDATE jobs SET status = :status, last_error = :err, updated_at = now(),
                    next_attempt_at = now() + make_interval(secs => :backoff)
                WHERE id = :id AND status = 'DISPATCHING'
                """)
                .param("status", dead ? "DEAD" : "PENDING").param("err", truncate(error)).param("backoff", backoffSeconds)
                .param("id", id).update();
    }

    /** Re-queues jobs stuck in DISPATCHING/DISPATCHED (crash or lost callback); exhausted ones become DEAD. */
    int requeueStale(Duration timeout) {
        return jdbc.sql("""
                UPDATE jobs SET status = CASE WHEN attempts >= max_attempts THEN 'DEAD' ELSE 'PENDING' END,
                    next_attempt_at = now(), last_error = 'Timed out waiting for AI service result', updated_at = now()
                WHERE status IN ('DISPATCHING', 'DISPATCHED') AND updated_at < now() - make_interval(secs => :secs)
                """).param("secs", timeout.toSeconds()).update();
    }

    /** Records a final result. Returns false if the job is unknown or already terminal. */
    boolean complete(UUID id, JobStatus status, String resultJson, String error) {
        return jdbc.sql("""
                UPDATE jobs SET status = :status, result = CAST(:result AS jsonb), last_error = :err,
                    completed_at = now(), updated_at = now()
                WHERE id = :id AND status IN ('PENDING', 'DISPATCHING', 'DISPATCHED')
                """)
                .param("status", status.name()).param("result", resultJson).param("err", truncate(error)).param("id", id)
                .update() == 1;
    }

    /** Idempotency guard for consumers; false if this message was already processed. */
    boolean markProcessed(String consumer, String messageId) {
        return jdbc.sql("""
                INSERT INTO processed_messages (consumer, message_id) VALUES (:c, :m) ON CONFLICT DO NOTHING
                """).param("c", consumer).param("m", messageId).update() == 1;
    }

    private static String truncate(String s) {
        return s == null ? null : s.length() > 1000 ? s.substring(0, 1000) : s;
    }

    private static Job map(ResultSet rs, int rowNum) throws SQLException {
        return new Job(
                rs.getObject("id", UUID.class),
                rs.getString("job_type"),
                JobStatus.valueOf(rs.getString("status")),
                rs.getString("payload"),
                rs.getString("result"),
                rs.getInt("attempts"),
                rs.getInt("max_attempts"),
                rs.getString("last_error"),
                rs.getString("correlation_id"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("completed_at", OffsetDateTime.class));
    }
}
