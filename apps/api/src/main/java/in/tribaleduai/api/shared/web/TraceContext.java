package in.tribaleduai.api.shared.web;

import java.util.UUID;
import org.slf4j.MDC;

/** Access to the current request's trace ID. */
public final class TraceContext {

    private TraceContext() {}

    /** The current trace ID, or a fresh one when called outside a request (e.g. scheduled jobs). */
    public static String currentOrNew() {
        String id = MDC.get(TraceIdFilter.MDC_KEY);
        return id != null ? id : UUID.randomUUID().toString();
    }
}
