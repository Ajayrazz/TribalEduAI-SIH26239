package in.tribaleduai.api.shared.web;

import java.util.List;

/**
 * Standard error envelope (R§7.2):
 * {@code {"error": {"code", "message", "fieldErrors": [...], "traceId"}}}.
 * Never carries stack traces, SQL, storage keys or prompts (R§7.7).
 */
public record ApiError(Body error) {

    public record Body(String code, String message, List<FieldError> fieldErrors, String traceId) {}

    public record FieldError(String field, String code, String message) {}

    public static ApiError of(String code, String message) {
        return of(code, message, List.of());
    }

    public static ApiError of(String code, String message, List<FieldError> fieldErrors) {
        return new ApiError(new Body(code, message, fieldErrors, TraceContext.currentOrNew()));
    }
}
