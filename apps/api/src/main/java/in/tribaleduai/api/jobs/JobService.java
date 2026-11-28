package in.tribaleduai.api.jobs;

import in.tribaleduai.api.audit.AuditEntry;
import in.tribaleduai.api.audit.AuditService;
import in.tribaleduai.api.jobs.Job.JobStatus;
import in.tribaleduai.api.shared.config.AppProperties;
import in.tribaleduai.api.shared.web.ApiException;
import in.tribaleduai.api.shared.web.TraceContext;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Public API of the jobs module. Other modules enqueue work here inside their own transaction
 * (transactional outbox, R§3.7); the {@link JobDispatcher} delivers it to the AI service.
 *
 * <p>Job results are stored as machine evidence only. Nothing in this module changes application or
 * decision state (R§3.10, D-005).
 */
@Service
public class JobService {

    static final String RESULT_CONSUMER = "ai-job-result";

    private final JobRepository repo;
    private final AuditService audit;
    private final ObjectMapper json;
    private final AppProperties props;

    JobService(JobRepository repo, AuditService audit, ObjectMapper json, AppProperties props) {
        this.repo = repo;
        this.audit = audit;
        this.json = json;
        this.props = props;
    }

    @Transactional
    public UUID enqueue(String jobType, Map<String, Object> payload) {
        String correlationId = TraceContext.currentOrNew();
        UUID id = repo.insert(jobType, json.writeValueAsString(payload), props.jobs().maxAttempts(), correlationId);
        audit.record(AuditEntry.system("JOB_ENQUEUED", "job", id.toString(), correlationId));
        return id;
    }

    public Optional<Job> find(UUID id) {
        return repo.findById(id);
    }

    /**
     * Ingests a result callback idempotently. A repeated {@code resultId} is acknowledged without effect.
     *
     * @return true if the result was applied, false if it was a duplicate delivery
     */
    @Transactional
    public boolean acceptResult(UUID jobId, JobResultCallback cb) {
        if (!repo.markProcessed(RESULT_CONSUMER, cb.resultId())) {
            return false;
        }
        Job job = repo.findById(jobId).orElseThrow(() -> ApiException.notFound("Job"));
        if (job.status().isTerminal()) {
            throw ApiException.conflict("JOB_ALREADY_COMPLETED", "This job already has a final result.");
        }
        JobStatus status = cb.status() == JobResultCallback.Outcome.SUCCEEDED ? JobStatus.SUCCEEDED : JobStatus.FAILED;
        String resultJson = cb.output() == null ? null : json.writeValueAsString(cb.output());
        if (!repo.complete(jobId, status, resultJson, cb.error())) {
            throw ApiException.conflict("JOB_ALREADY_COMPLETED", "This job already has a final result.");
        }
        audit.record(AuditEntry.service("AI_JOB_RESULT_RECEIVED", "job", jobId.toString(), job.correlationId()));
        return true;
    }
}
