package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.identity.AuthenticatedUser;
import in.tribaleduai.api.shared.web.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.security.authorization.event.AuthorizationDeniedEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Audits logouts and authorisation denials of signed-in users (R§8.8 "repeated denied access" alerting needs these). */
@Component
class SecurityAuditListeners implements LogoutHandler {

    private final IdentityAudit audit;
    private final ClientIp clientIp;

    SecurityAuditListeners(IdentityAudit audit, ClientIp clientIp) {
        this.audit = audit;
        this.clientIp = clientIp;
    }

    @Override
    public void logout(HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response, Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser u) {
            audit.record("LOGOUT", u.id(), u.id(), null, clientIp.of(request));
        }
    }

    @EventListener
    void onDenied(AuthorizationDeniedEvent<?> event) {
        Authentication auth = event.getAuthentication().get();
        if (auth == null || !(auth.getPrincipal() instanceof AuthenticatedUser u)) {
            return; // anonymous requests are answered with 401 and not audited individually
        }
        String path = null;
        String ip = null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            path = attrs.getRequest().getMethod() + " " + attrs.getRequest().getRequestURI();
            ip = clientIp.of(attrs.getRequest());
        }
        audit.record("ACCESS_DENIED", u.id(), (UUID) null, path, ip);
    }
}
