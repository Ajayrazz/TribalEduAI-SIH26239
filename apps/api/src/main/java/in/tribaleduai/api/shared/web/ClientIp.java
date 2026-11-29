package in.tribaleduai.api.shared.web;

import in.tribaleduai.api.shared.config.AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/** Resolves the client IP for rate limiting and audit. X-Forwarded-For is trusted only when configured (API reachable solely via the proxy). */
@Component
public class ClientIp {

    private final boolean trustForwardedFor;

    public ClientIp(AppProperties props) {
        this.trustForwardedFor = props.security().trustForwardedFor();
    }

    public String of(HttpServletRequest request) {
        if (trustForwardedFor) {
            String xff = request.getHeader("X-Forwarded-For");
            if (xff != null && !xff.isBlank()) {
                return xff.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }
}
