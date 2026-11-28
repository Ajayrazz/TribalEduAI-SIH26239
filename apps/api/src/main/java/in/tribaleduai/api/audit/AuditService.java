package in.tribaleduai.api.audit;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Append-only, hash-chained audit log (FR-AUD-01, R§8.8, D-023).
 *
 * <p>Each row's {@code row_hash = SHA-256(prev_hash | canonical fields)}. Appends are serialised with a
 * transaction-scoped advisory lock so the chain stays linear across API replicas. UPDATE/DELETE/TRUNCATE are
 * blocked by database triggers. Callers should invoke {@link #record} inside their business transaction so
 * the audit row commits atomically with the change it describes.
 */
@Service
public class AuditService {

    static final String GENESIS = "0".repeat(64);
    private static final long CHAIN_LOCK_KEY = 0x7EA_A0D1L;

    private final JdbcClient jdbc;

    public AuditService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public UUID record(AuditEntry entry) {
        Objects.requireNonNull(entry.action(), "action");
        Objects.requireNonNull(entry.resourceType(), "resourceType");
        jdbc.sql("SELECT 1 FROM (SELECT pg_advisory_xact_lock(?)) AS chain_lock").param(CHAIN_LOCK_KEY)
                .query(Integer.class).single();

        String prevHash = jdbc.sql("SELECT row_hash FROM audit_events ORDER BY seq DESC LIMIT 1")
                .query(String.class).optional().orElse(GENESIS);
        UUID id = UUID.randomUUID();
        Instant occurredAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        String rowHash = hash(prevHash, id, entry, occurredAt);

        jdbc.sql("""
                INSERT INTO audit_events (id, actor_id, actor_type, action, resource_type, resource_id, reason,
                    before_hash, after_hash, ip_hash, correlation_id, occurred_at, prev_hash, row_hash)
                VALUES (:id, :actorId, :actorType, :action, :resourceType, :resourceId, :reason,
                    :beforeHash, :afterHash, :ipHash, :correlationId, :occurredAt, :prevHash, :rowHash)
                """)
                .param("id", id)
                .param("actorId", entry.actorId())
                .param("actorType", entry.actorType().name())
                .param("action", entry.action())
                .param("resourceType", entry.resourceType())
                .param("resourceId", entry.resourceId())
                .param("reason", entry.reason())
                .param("beforeHash", entry.beforeHash())
                .param("afterHash", entry.afterHash())
                .param("ipHash", entry.ipHash())
                .param("correlationId", entry.correlationId())
                .param("occurredAt", OffsetDateTime.ofInstant(occurredAt, ZoneOffset.UTC))
                .param("prevHash", prevHash)
                .param("rowHash", rowHash)
                .update();
        return id;
    }

    /** Recomputes the whole chain. Returns the sequence number of the first broken link, or -1 if intact. */
    @Transactional(readOnly = true)
    public long verifyChain() {
        List<StoredEvent> events = jdbc.sql("""
                SELECT seq, id, actor_id, actor_type, action, resource_type, resource_id, reason, before_hash,
                       after_hash, ip_hash, correlation_id, occurred_at, prev_hash, row_hash
                FROM audit_events ORDER BY seq
                """)
                .query((rs, n) -> new StoredEvent(
                        rs.getLong("seq"),
                        rs.getObject("id", UUID.class),
                        new AuditEntry(
                                rs.getObject("actor_id", UUID.class),
                                AuditEntry.ActorType.valueOf(rs.getString("actor_type")),
                                rs.getString("action"),
                                rs.getString("resource_type"),
                                rs.getString("resource_id"),
                                rs.getString("reason"),
                                rs.getString("before_hash"),
                                rs.getString("after_hash"),
                                rs.getString("ip_hash"),
                                rs.getString("correlation_id")),
                        rs.getObject("occurred_at", OffsetDateTime.class).toInstant(),
                        rs.getString("prev_hash"),
                        rs.getString("row_hash")))
                .list();
        String expectedPrev = GENESIS;
        for (StoredEvent e : events) {
            if (!e.prevHash().equals(expectedPrev)
                    || !e.rowHash().equals(hash(e.prevHash(), e.id(), e.entry(), e.occurredAt()))) {
                return e.seq();
            }
            expectedPrev = e.rowHash();
        }
        return -1;
    }

    static String hash(String prevHash, UUID id, AuditEntry e, Instant occurredAt) {
        String canonical = String.join("|",
                prevHash, id.toString(), str(e.actorId()), e.actorType().name(), e.action(), e.resourceType(),
                str(e.resourceId()), str(e.reason()), str(e.beforeHash()), str(e.afterHash()), str(e.ipHash()),
                str(e.correlationId()), occurredAt.toString());
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    private record StoredEvent(long seq, UUID id, AuditEntry entry, Instant occurredAt, String prevHash, String rowHash) {}
}
