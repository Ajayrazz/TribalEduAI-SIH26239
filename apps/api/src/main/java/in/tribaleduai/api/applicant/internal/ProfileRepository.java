package in.tribaleduai.api.applicant.internal;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ProfileRepository {

    /** Row as stored: date of birth still encrypted, income in minor units (paise). */
    record ProfileRow(UUID id, UUID userId, long rowVersion, boolean demo, String fullName, byte[] dobEnc, String gender,
                      String mobile, String addressLine, String pinCode, UUID stateId, UUID districtId, String stCommunity,
                      Boolean isPvtg, Boolean hasDisability, UUID institutionId, String courseLevel, String courseName,
                      Integer currentYearOfStudy, BigDecimal lastExamPercentage, Long incomeMinor, String bankIfsc,
                      String bankLast4, Boolean bankHolderIsApplicant, Boolean aadhaarSeededDeclared, OffsetDateTime updatedAt) {}

    private final JdbcClient jdbc;

    ProfileRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<ProfileRow> findByUser(UUID userId) {
        return jdbc.sql("SELECT * FROM applicant_profiles WHERE user_id = ?").param(userId).query(ProfileRepository::map).optional();
    }

    /** Creates an empty profile if missing (idempotent under concurrency). */
    ProfileRow getOrCreate(UUID userId, boolean demo) {
        jdbc.sql("INSERT INTO applicant_profiles (user_id, is_demo) VALUES (?, ?) ON CONFLICT (user_id) DO NOTHING")
                .param(userId).param(demo).update();
        return findByUser(userId).orElseThrow();
    }

    /** Optimistic update: returns false if rowVersion no longer matches. */
    boolean update(ProfileRow p, long expectedVersion) {
        return jdbc.sql("""
                UPDATE applicant_profiles SET full_name = :fullName, date_of_birth_enc = :dob, gender = :gender, mobile = :mobile,
                    address_line = :address, pin_code = :pin, state_id = :state, district_id = :district, st_community = :st,
                    is_pvtg = :pvtg, has_disability = :disability, institution_id = :inst, course_level = :level,
                    course_name = :course, current_year_of_study = :year, last_exam_percentage = :pct,
                    annual_family_income_minor = :income, bank_ifsc = :ifsc, bank_account_last4 = :last4,
                    bank_holder_is_applicant = :holder, aadhaar_seeded_declared = :aadhaar,
                    updated_at = now(), row_version = row_version + 1
                WHERE id = :id AND row_version = :expected
                """)
                .param("fullName", p.fullName()).param("dob", p.dobEnc()).param("gender", p.gender()).param("mobile", p.mobile())
                .param("address", p.addressLine()).param("pin", p.pinCode()).param("state", p.stateId())
                .param("district", p.districtId()).param("st", p.stCommunity()).param("pvtg", p.isPvtg())
                .param("disability", p.hasDisability()).param("inst", p.institutionId()).param("level", p.courseLevel())
                .param("course", p.courseName()).param("year", p.currentYearOfStudy()).param("pct", p.lastExamPercentage())
                .param("income", p.incomeMinor()).param("ifsc", p.bankIfsc()).param("last4", p.bankLast4())
                .param("holder", p.bankHolderIsApplicant()).param("aadhaar", p.aadhaarSeededDeclared())
                .param("id", p.id()).param("expected", expectedVersion)
                .update() == 1;
    }

    void addHistory(UUID profileId, long newVersion, List<String> fields, UUID changedBy) {
        jdbc.sql("INSERT INTO applicant_profile_history (profile_id, row_version, changed_fields, changed_by) VALUES (?, ?, ?, ?)")
                .param(profileId).param(newVersion).param(fields.toArray(String[]::new)).param(changedBy).update();
    }

    record HistoryRow(long rowVersion, List<String> fields, UUID changedBy, OffsetDateTime changedAt) {}

    List<HistoryRow> history(UUID profileId) {
        return jdbc.sql("SELECT row_version, changed_fields, changed_by, changed_at FROM applicant_profile_history WHERE profile_id = ? ORDER BY changed_at DESC LIMIT 100")
                .param(profileId)
                .query((rs, n) -> new HistoryRow(rs.getLong(1), List.of((String[]) rs.getArray(2).getArray()),
                        rs.getObject(3, UUID.class), rs.getObject(4, OffsetDateTime.class)))
                .list();
    }

    private static ProfileRow map(ResultSet rs, int n) throws SQLException {
        return new ProfileRow(rs.getObject("id", UUID.class), rs.getObject("user_id", UUID.class), rs.getLong("row_version"),
                rs.getBoolean("is_demo"), rs.getString("full_name"), rs.getBytes("date_of_birth_enc"), rs.getString("gender"),
                rs.getString("mobile"), rs.getString("address_line"), rs.getString("pin_code"),
                rs.getObject("state_id", UUID.class), rs.getObject("district_id", UUID.class), rs.getString("st_community"),
                (Boolean) rs.getObject("is_pvtg"), (Boolean) rs.getObject("has_disability"),
                rs.getObject("institution_id", UUID.class), rs.getString("course_level"), rs.getString("course_name"),
                (Integer) rs.getObject("current_year_of_study", Integer.class), rs.getBigDecimal("last_exam_percentage"),
                (Long) rs.getObject("annual_family_income_minor", Long.class), rs.getString("bank_ifsc"),
                rs.getString("bank_account_last4"), (Boolean) rs.getObject("bank_holder_is_applicant"),
                (Boolean) rs.getObject("aadhaar_seeded_declared"), rs.getObject("updated_at", OffsetDateTime.class));
    }
}
