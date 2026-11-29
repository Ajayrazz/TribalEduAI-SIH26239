package in.tribaleduai.api.scheme;

import java.util.Optional;
import java.util.UUID;

/** Public API for seeding scheme configuration (DEMO). Publishing always requires a second scheme admin (never seeded). */
public interface SchemeProvisioning {

    Optional<UUID> schemeId(String code);

    /** Creates the scheme and a DRAFT version from a JSON document (scheme metadata + version content). */
    UUID createFromDocument(String json, UUID actorId);

    /** Validates and submits a DRAFT for review (IN_REVIEW). */
    void submit(UUID versionId, UUID actorId);
}
