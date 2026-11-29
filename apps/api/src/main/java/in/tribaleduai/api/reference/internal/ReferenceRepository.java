package in.tribaleduai.api.reference.internal;

import in.tribaleduai.api.reference.ReferenceLookup;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ReferenceRepository implements ReferenceLookup {

    private final JdbcClient jdbc;

    ReferenceRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<StateRef> states() {
        return jdbc.sql("SELECT id, code, name, is_demo FROM states ORDER BY name")
                .query((rs, n) -> new StateRef(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3), rs.getBoolean(4))).list();
    }

    List<DistrictRef> districts(UUID stateId) {
        return jdbc.sql("SELECT id, state_id, code, name, is_demo FROM districts WHERE state_id = ? ORDER BY name").param(stateId)
                .query((rs, n) -> new DistrictRef(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getString(3),
                        rs.getString(4), rs.getBoolean(5))).list();
    }

    List<InstitutionRef> institutions(UUID districtId) {
        return jdbc.sql(INSTITUTION_SQL + " WHERE i.district_id = ? ORDER BY i.name").param(districtId).query(this::mapInstitution).list();
    }

    @Override
    public Optional<StateRef> state(UUID id) {
        return jdbc.sql("SELECT id, code, name, is_demo FROM states WHERE id = ?").param(id)
                .query((rs, n) -> new StateRef(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3), rs.getBoolean(4))).optional();
    }

    @Override
    public Optional<DistrictRef> district(UUID id) {
        return jdbc.sql("SELECT id, state_id, code, name, is_demo FROM districts WHERE id = ?").param(id)
                .query((rs, n) -> new DistrictRef(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getString(3),
                        rs.getString(4), rs.getBoolean(5))).optional();
    }

    @Override
    public Optional<InstitutionRef> institution(UUID id) {
        return jdbc.sql(INSTITUTION_SQL + " WHERE i.id = ?").param(id).query(this::mapInstitution).optional();
    }

    @Override
    public Optional<String> scopeName(String scopeType, UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        return switch (scopeType) {
            case "STATE" -> state(id).map(StateRef::name);
            case "DISTRICT" -> district(id).map(DistrictRef::name);
            case "INSTITUTION" -> institution(id).map(InstitutionRef::name);
            default -> Optional.empty();
        };
    }

    private static final String INSTITUTION_SQL = """
            SELECT i.id, i.code, i.name, i.category, i.district_id, d.state_id, i.empanelled, i.is_demo
            FROM institutions i JOIN districts d ON d.id = i.district_id""";

    private InstitutionRef mapInstitution(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        return new InstitutionRef(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3), rs.getString(4),
                rs.getObject(5, UUID.class), rs.getObject(6, UUID.class), rs.getBoolean(7), rs.getBoolean(8));
    }
}
