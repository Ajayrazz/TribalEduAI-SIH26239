package in.tribaleduai.api.audit;

import java.util.UUID;

/**
 * One auditable action (R§8.8): actor, action, target, reason, correlation ID and optional before/after hashes.
 * Never put raw PII into {@code reason}; reference records by ID instead.
 */
public record AuditEntry(
        UUID actorId,
        ActorType actorType,
        String action,
        String resourceType,
        String resourceId,
        String reason,
        String beforeHash,
        String afterHash,
        String ipHash,
        String correlationId) {

    public enum ActorType { USER, SERVICE, SYSTEM }

    public static AuditEntry service(String action, String resourceType, String resourceId, String correlationId) {
        return new AuditEntry(null, ActorType.SERVICE, action, resourceType, resourceId, null, null, null, null, correlationId);
    }

    public static AuditEntry system(String action, String resourceType, String resourceId, String correlationId) {
        return new AuditEntry(null, ActorType.SYSTEM, action, resourceType, resourceId, null, null, null, null, correlationId);
    }
}
