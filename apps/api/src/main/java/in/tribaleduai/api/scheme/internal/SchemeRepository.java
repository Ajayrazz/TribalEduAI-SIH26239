package in.tribaleduai.api.scheme.internal;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class SchemeRepository {

    record SchemeRow(UUID id, String code, String nameEn, String nameHi, String descriptionEn, String descriptionHi,
                     String category, String administeredBy, String ownerDepartment, boolean demo, OffsetDateTime createdAt) {}

    record VersionRow(UUID id, UUID schemeId, String academicYear, int versionNo, String status, LocalDate opensOn, LocalDate closesOn,
                      String sourceRef, String sourceUri, String sourceChecksum, String configJson, String formSchema,
                      String documentRequirements, String workflowStages, String rulesJson, String rulesHash, String contentHash,
                      boolean demo, UUID createdBy, OffsetDateTime createdAt, OffsetDateTime updatedAt, UUID submittedBy,
                      OffsetDateTime submittedAt, UUID approvedBy, OffsetDateTime publishedAt, OffsetDateTime retiredAt, long rowVersion) {}

    record ReviewRow(String action, UUID actorId, String actorEmail, String notes, OffsetDateTime actedAt) {}

    private static final String V_COLS = """
            id, scheme_id, academic_year, version_no, status, opens_on, closes_on, source_ref, source_uri, source_checksum,
            config_json::text AS config_json, form_schema::text AS form_schema, document_requirements::text AS document_requirements,
            workflow_stages::text AS workflow_stages, rules_json::text AS rules_json, rules_hash, content_hash, is_demo, created_by,
            created_at, updated_at, submitted_by, submitted_at, approved_by, published_at, retired_at, row_version""";

    private final JdbcClient jdbc;

    SchemeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // ---- schemes ----
    UUID insertScheme(String code, String nameEn, String nameHi, String descEn, String descHi, String category,
                      String administeredBy, String ownerDepartment, boolean demo, UUID createdBy) {
        return jdbc.sql("""
                INSERT INTO schemes (code, name_en, name_hi, description_en, description_hi, category, administered_by, owner_department, is_demo, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """).params(code, nameEn, nameHi, descEn, descHi, category, administeredBy, ownerDepartment, demo, createdBy)
                .query(UUID.class).single();
    }

    Optional<SchemeRow> scheme(UUID id) {
        return jdbc.sql("SELECT * FROM schemes WHERE id = ?").param(id).query(SchemeRepository::mapScheme).optional();
    }

    Optional<SchemeRow> schemeByCode(String code) {
        return jdbc.sql("SELECT * FROM schemes WHERE code = ?").param(code).query(SchemeRepository::mapScheme).optional();
    }

    List<SchemeRow> schemes() {
        return jdbc.sql("SELECT * FROM schemes ORDER BY name_en").query(SchemeRepository::mapScheme).list();
    }

    // ---- versions ----
    int nextVersionNo(UUID schemeId, String academicYear) {
        return jdbc.sql("SELECT COALESCE(MAX(version_no), 0) + 1 FROM scheme_versions WHERE scheme_id = ? AND academic_year = ?")
                .param(schemeId).param(academicYear).query(Integer.class).single();
    }

    UUID insertVersion(UUID schemeId, String academicYear, int versionNo, Fields f, boolean demo, UUID createdBy) {
        return jdbc.sql("""
                INSERT INTO scheme_versions (scheme_id, academic_year, version_no, status, opens_on, closes_on, source_ref, source_uri,
                    source_checksum, config_json, form_schema, document_requirements, workflow_stages, rules_json, is_demo, created_by)
                VALUES (:scheme, :year, :no, 'DRAFT', :opens, :closes, :ref, :uri, :sum, CAST(:config AS jsonb), CAST(:form AS jsonb),
                    CAST(:docs AS jsonb), CAST(:stages AS jsonb), CAST(:rules AS jsonb), :demo, :by) RETURNING id
                """).param("scheme", schemeId).param("year", academicYear).param("no", versionNo)
                .param("opens", f.opensOn()).param("closes", f.closesOn()).param("ref", f.sourceRef()).param("uri", f.sourceUri())
                .param("sum", f.sourceChecksum()).param("config", f.config()).param("form", f.formSchema())
                .param("docs", f.documentRequirements()).param("stages", f.workflowStages()).param("rules", f.rules())
                .param("demo", demo).param("by", createdBy).query(UUID.class).single();
    }

    /** Editable fields of a DRAFT (JSON sections as text). */
    record Fields(LocalDate opensOn, LocalDate closesOn, String sourceRef, String sourceUri, String sourceChecksum, String config,
                  String formSchema, String documentRequirements, String workflowStages, String rules) {}

    boolean updateDraft(UUID id, long expectedVersion, Fields f) {
        return jdbc.sql("""
                UPDATE scheme_versions SET opens_on = :opens, closes_on = :closes, source_ref = :ref, source_uri = :uri, source_checksum = :sum,
                    config_json = CAST(:config AS jsonb), form_schema = CAST(:form AS jsonb), document_requirements = CAST(:docs AS jsonb),
                    workflow_stages = CAST(:stages AS jsonb), rules_json = CAST(:rules AS jsonb), updated_at = now(), row_version = row_version + 1
                WHERE id = :id AND status = 'DRAFT' AND row_version = :expected
                """).param("opens", f.opensOn()).param("closes", f.closesOn()).param("ref", f.sourceRef()).param("uri", f.sourceUri())
                .param("sum", f.sourceChecksum()).param("config", f.config()).param("form", f.formSchema())
                .param("docs", f.documentRequirements()).param("stages", f.workflowStages()).param("rules", f.rules())
                .param("id", id).param("expected", expectedVersion).update() == 1;
    }

    Optional<VersionRow> version(UUID id) {
        return jdbc.sql("SELECT " + V_COLS + " FROM scheme_versions WHERE id = ?").param(id).query(SchemeRepository::mapVersion).optional();
    }

    List<VersionRow> versions(UUID schemeId) {
        return jdbc.sql("SELECT " + V_COLS + " FROM scheme_versions WHERE scheme_id = ? ORDER BY academic_year DESC, version_no DESC")
                .param(schemeId).query(SchemeRepository::mapVersion).list();
    }

    List<VersionRow> published() {
        return jdbc.sql("SELECT " + V_COLS + " FROM scheme_versions WHERE status = 'PUBLISHED' ORDER BY academic_year DESC")
                .query(SchemeRepository::mapVersion).list();
    }

    boolean submit(UUID id, UUID submittedBy, String rulesHash) {
        return jdbc.sql("""
                UPDATE scheme_versions SET status = 'IN_REVIEW', submitted_by = ?, submitted_at = now(), rules_hash = ?,
                    updated_at = now(), row_version = row_version + 1
                WHERE id = ? AND status = 'DRAFT'
                """).params(submittedBy, rulesHash, id).update() == 1;
    }

    boolean returnToDraft(UUID id) {
        return jdbc.sql("""
                UPDATE scheme_versions SET status = 'DRAFT', submitted_by = NULL, submitted_at = NULL, rules_hash = NULL,
                    updated_at = now(), row_version = row_version + 1
                WHERE id = ? AND status = 'IN_REVIEW'
                """).param(id).update() == 1;
    }

    void retirePublished(UUID schemeId, String academicYear) {
        jdbc.sql("UPDATE scheme_versions SET status = 'RETIRED', retired_at = now(), row_version = row_version + 1 WHERE scheme_id = ? AND academic_year = ? AND status = 'PUBLISHED'")
                .param(schemeId).param(academicYear).update();
    }

    boolean retire(UUID id) {
        return jdbc.sql("UPDATE scheme_versions SET status = 'RETIRED', retired_at = now(), row_version = row_version + 1 WHERE id = ? AND status = 'PUBLISHED'")
                .param(id).update() == 1;
    }

    boolean publish(UUID id, UUID approvedBy, String contentHash) {
        return jdbc.sql("""
                UPDATE scheme_versions SET status = 'PUBLISHED', approved_by = :by, published_at = now(), content_hash = :hash,
                    updated_at = now(), row_version = row_version + 1
                WHERE id = :id AND status = 'IN_REVIEW'
                """).param("by", approvedBy).param("hash", contentHash).param("id", id).update() == 1;
    }

    void addReview(UUID versionId, String action, UUID actorId, String notes) {
        jdbc.sql("INSERT INTO scheme_version_reviews (version_id, action, actor_id, notes) VALUES (?, ?, ?, ?)")
                .params(versionId, action, actorId, notes).update();
    }

    List<ReviewRow> reviews(UUID versionId) {
        return jdbc.sql("""
                SELECT r.action, r.actor_id, u.email_norm, r.notes, r.acted_at FROM scheme_version_reviews r
                LEFT JOIN users u ON u.id = r.actor_id WHERE r.version_id = ? ORDER BY r.acted_at, r.id
                """).param(versionId)
                .query((rs, n) -> new ReviewRow(rs.getString(1), rs.getObject(2, UUID.class), rs.getString(3), rs.getString(4),
                        rs.getObject(5, OffsetDateTime.class))).list();
    }

    private static SchemeRow mapScheme(ResultSet rs, int n) throws SQLException {
        return new SchemeRow(rs.getObject("id", UUID.class), rs.getString("code"), rs.getString("name_en"), rs.getString("name_hi"),
                rs.getString("description_en"), rs.getString("description_hi"), rs.getString("category"), rs.getString("administered_by"),
                rs.getString("owner_department"), rs.getBoolean("is_demo"), rs.getObject("created_at", OffsetDateTime.class));
    }

    private static VersionRow mapVersion(ResultSet rs, int n) throws SQLException {
        return new VersionRow(rs.getObject("id", UUID.class), rs.getObject("scheme_id", UUID.class), rs.getString("academic_year"),
                rs.getInt("version_no"), rs.getString("status"), rs.getObject("opens_on", LocalDate.class),
                rs.getObject("closes_on", LocalDate.class), rs.getString("source_ref"), rs.getString("source_uri"),
                rs.getString("source_checksum"), rs.getString("config_json"), rs.getString("form_schema"),
                rs.getString("document_requirements"), rs.getString("workflow_stages"), rs.getString("rules_json"),
                rs.getString("rules_hash"), rs.getString("content_hash"), rs.getBoolean("is_demo"), rs.getObject("created_by", UUID.class),
                rs.getObject("created_at", OffsetDateTime.class), rs.getObject("updated_at", OffsetDateTime.class),
                rs.getObject("submitted_by", UUID.class), rs.getObject("submitted_at", OffsetDateTime.class),
                rs.getObject("approved_by", UUID.class), rs.getObject("published_at", OffsetDateTime.class),
                rs.getObject("retired_at", OffsetDateTime.class), rs.getLong("row_version"));
    }
}
