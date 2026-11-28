package in.tribaleduai.api.jobs;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Read model of an asynchronous job. {@code payloadJson}/{@code resultJson} are raw JSON strings. */
public record Job(
        UUID id,
        String jobType,
        JobStatus status,
        String payloadJson,
        String resultJson,
        int attempts,
        int maxAttempts,
        String lastError,
        String correlationId,
        OffsetDateTime createdAt,
        OffsetDateTime completedAt) {

    public enum JobStatus { PENDING, DISPATCHING, DISPATCHED, SUCCEEDED, FAILED, DEAD;

        public boolean isTerminal() {
            return this == SUCCEEDED || this == FAILED || this == DEAD;
        }
    }

    /** Known job types. The AI service rejects types it does not implement. */
    public static final class Types {
        public static final String PING = "PING";
        public static final String DOCUMENT_PROCESS = "DOCUMENT_PROCESS";

        private Types() {}
    }
}
