package in.tribaleduai.api.shared.web;

/** Standard success envelope (R§7.2): {@code {"data": ..., "meta": {"traceId": ...}}}. */
public record ApiResponse<T>(T data, Meta meta) {

    public record Meta(String traceId) {}

    public static <T> ApiResponse<T> of(T data) {
        return new ApiResponse<>(data, new Meta(TraceContext.currentOrNew()));
    }
}
