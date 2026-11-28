package in.tribaleduai.api.jobs;

import in.tribaleduai.api.shared.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Relays PENDING jobs to the AI service (transactional outbox relay, D-013r).
 * Retries with exponential backoff; exhausted jobs become DEAD (dead-letter) for operator review.
 */
@Component
@ConditionalOnProperty(prefix = "tribaleduai.jobs", name = "dispatcher-enabled", havingValue = "true", matchIfMissing = true)
class JobDispatcher {

    private static final Logger log = LoggerFactory.getLogger(JobDispatcher.class);

    private final JobRepository repo;
    private final AiServiceClient ai;
    private final AppProperties props;

    JobDispatcher(JobRepository repo, AiServiceClient ai, AppProperties props) {
        this.repo = repo;
        this.ai = ai;
        this.props = props;
    }

    @Scheduled(fixedDelayString = "${tribaleduai.jobs.dispatch-interval}")
    void tick() {
        int stale = repo.requeueStale(props.jobs().dispatchTimeout());
        if (stale > 0) {
            log.warn("Re-queued {} stale job(s) with no AI result", stale);
        }
        for (Job job : repo.claimDue(props.jobs().batchSize())) {
            dispatch(job);
        }
    }

    void dispatch(Job job) {
        MDC.put("traceId", job.correlationId());
        try {
            ai.submit(job);
            repo.markDispatched(job.id());
        } catch (RuntimeException e) {
            log.warn("Dispatch of job {} ({}) failed on attempt {}: {}", job.id(), job.jobType(), job.attempts(), e.getMessage());
            repo.markDispatchFailed(job.id(), job.attempts(), job.maxAttempts(), e.getClass().getSimpleName() + ": " + e.getMessage());
        } finally {
            MDC.remove("traceId");
        }
    }
}
