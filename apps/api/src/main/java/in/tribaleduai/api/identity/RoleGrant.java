package in.tribaleduai.api.identity;

import java.io.Serializable;
import java.util.UUID;

/** One scoped role grant. {@code scopeId} is null for GLOBAL. Serializable because it lives in the Redis-backed session. */
public record RoleGrant(UUID grantId, Role role, ScopeType scopeType, UUID scopeId) implements Serializable {}
