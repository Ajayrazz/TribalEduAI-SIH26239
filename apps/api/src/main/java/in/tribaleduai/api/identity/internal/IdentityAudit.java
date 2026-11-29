package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.audit.AuditEntry;
import in.tribaleduai.api.audit.AuditService;
import in.tribaleduai.api.shared.crypto.KeyedHasher;
import in.tribaleduai.api.shared.web.TraceContext;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Authentication and administration audit events (FR-AUD-01, R§8.8). Emails and IPs are recorded only as keyed hashes. */
@Component
class IdentityAudit {

    private final AuditService audit;
    private final KeyedHasher hasher;

    IdentityAudit(AuditService audit, KeyedHasher hasher) {
        this.audit = audit;
        this.hasher = hasher;
    }

    void record(String action, UUID actorId, UUID targetUserId, String reason, String clientIp) {
        audit.record(new AuditEntry(actorId, actorId == null ? AuditEntry.ActorType.SYSTEM : AuditEntry.ActorType.USER,
                action, "user", targetUserId == null ? null : targetUserId.toString(), reason, null, null,
                clientIp == null ? null : hasher.hash("ip", clientIp), TraceContext.currentOrNew()));
    }

    /** For events about an email that may not belong to any account (no enumeration of users in the audit log either). */
    void recordAnonymous(String action, String email, String clientIp) {
        audit.record(new AuditEntry(null, AuditEntry.ActorType.SYSTEM, action, "email", hasher.hash("email", UserRepository.normalize(email)),
                null, null, null, clientIp == null ? null : hasher.hash("ip", clientIp), TraceContext.currentOrNew()));
    }
}
