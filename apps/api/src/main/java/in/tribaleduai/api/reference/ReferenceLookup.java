package in.tribaleduai.api.reference;

import java.util.Optional;
import java.util.UUID;

/** Public API of the reference module: resolves geography and institutions (used for validation and officer jurisdiction). */
public interface ReferenceLookup {

    record StateRef(UUID id, String code, String name, boolean demo) {}

    record DistrictRef(UUID id, UUID stateId, String code, String name, boolean demo) {}

    record InstitutionRef(UUID id, String code, String name, String category, UUID districtId, UUID stateId,
                          boolean empanelled, boolean demo) {}

    Optional<StateRef> state(UUID id);

    Optional<DistrictRef> district(UUID id);

    Optional<InstitutionRef> institution(UUID id);

    /** Display name of a scope target (state, district or institution), if it exists. */
    Optional<String> scopeName(String scopeType, UUID id);
}
