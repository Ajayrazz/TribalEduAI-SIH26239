package in.tribaleduai.api.demo;

import in.tribaleduai.api.identity.Role;
import in.tribaleduai.api.identity.ScopeType;
import in.tribaleduai.api.identity.UserProvisioning;
import in.tribaleduai.api.identity.UserProvisioning.GrantSpec;
import in.tribaleduai.api.scheme.SchemeProvisioning;
import in.tribaleduai.api.shared.config.AppProperties;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds DEMO data when {@code tribaleduai.demo.seed=true} (never in production).
 * <ul>
 *   <li>Geography: two real States with real district names (public reference data), flagged is_demo.</li>
 *   <li>Institutions: <b>fictional</b>, named "(DEMO)", with DEMO codes; they do not represent real institutions.</li>
 *   <li>Accounts: one per role on the reserved {@code .test} domain; password from DEMO_ACCOUNT_PASSWORD (never in git).</li>
 *   <li>Schemes: the Post-Matric (ST) DEMO configuration transcribed from SRC-001, created by scheme.admin1 and submitted
 *       for review only. It is <b>never auto-published</b>: a second scheme admin must check it against the PDF and approve it.</li>
 * </ul>
 */
@Component
@Order(10)
class DemoSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoSeeder.class);
    private final AppProperties props;
    private final JdbcClient jdbc;
    private final UserProvisioning provisioning;
    private final SchemeProvisioning schemes;

    DemoSeeder(AppProperties props, JdbcClient jdbc, UserProvisioning provisioning, SchemeProvisioning schemes) {
        this.props = props;
        this.jdbc = jdbc;
        this.provisioning = provisioning;
        this.schemes = schemes;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!props.demo().seed()) {
            return;
        }
        if (props.isProduction()) {
            log.warn("DEMO_SEED ignored in production");
            return;
        }
        UUID jh = state("JH", "Jharkhand");
        UUID od = state("OD", "Odisha");
        UUID ranchi = district(jh, "RAN", "Ranchi");
        UUID khunti = district(jh, "KHU", "Khunti");
        UUID mayurbhanj = district(od, "MAY", "Mayurbhanj");
        UUID koraput = district(od, "KOR", "Koraput");
        UUID inst1 = institution("DEMO-INST-001", "Demo Government Degree College, Ranchi (DEMO)", "GOVERNMENT", ranchi, true);
        institution("DEMO-INST-002", "Demo Polytechnic Institute, Khunti (DEMO)", "DIPLOMA", khunti, true);
        institution("DEMO-INST-003", "Demo State University Campus, Mayurbhanj (DEMO)", "UGC_UNIVERSITY_COLLEGE", mayurbhanj, true);
        institution("DEMO-INST-004", "Demo Higher Secondary School, Koraput (DEMO)", "SCHOOL_XI_XII", koraput, true);

        String pw = props.demo().accountPassword();
        if (pw == null || pw.length() < 10) {
            log.warn("DEMO_ACCOUNT_PASSWORD not set (min 10 chars); DEMO reference data seeded, accounts skipped");
            return;
        }
        account("applicant.demo@tribaleduai.test", pw, new GrantSpec(Role.APPLICANT, ScopeType.GLOBAL, null));
        account("institute.ranchi.demo@tribaleduai.test", pw, new GrantSpec(Role.INSTITUTION_VERIFIER, ScopeType.INSTITUTION, inst1));
        account("district.ranchi.demo@tribaleduai.test", pw, new GrantSpec(Role.DISTRICT_OFFICER, ScopeType.DISTRICT, ranchi));
        account("state.jharkhand.demo@tribaleduai.test", pw, new GrantSpec(Role.STATE_OFFICER, ScopeType.STATE, jh));
        account("ministry.demo@tribaleduai.test", pw, new GrantSpec(Role.MINISTRY_SCRUTINY_OFFICER, ScopeType.GLOBAL, null));
        account("committee.demo@tribaleduai.test", pw, new GrantSpec(Role.SELECTION_COMMITTEE_MEMBER, ScopeType.GLOBAL, null));
        account("approver.demo@tribaleduai.test", pw, new GrantSpec(Role.APPROVING_AUTHORITY, ScopeType.GLOBAL, null));
        account("scheme.admin1.demo@tribaleduai.test", pw, new GrantSpec(Role.SCHEME_ADMIN, ScopeType.GLOBAL, null));
        account("scheme.admin2.demo@tribaleduai.test", pw, new GrantSpec(Role.SCHEME_ADMIN, ScopeType.GLOBAL, null));
        account("fellowship.demo@tribaleduai.test", pw, new GrantSpec(Role.FELLOWSHIP_ADMIN, ScopeType.GLOBAL, null));
        account("grievance.demo@tribaleduai.test", pw, new GrantSpec(Role.GRIEVANCE_OFFICER, ScopeType.GLOBAL, null));
        account("auditor.demo@tribaleduai.test", pw, new GrantSpec(Role.AUDITOR, ScopeType.GLOBAL, null));
        account("sysadmin.demo@tribaleduai.test", pw, new GrantSpec(Role.SYSTEM_ADMIN, ScopeType.GLOBAL, null));
        log.info("DEMO data ready: 2 states, 4 districts, 4 fictional institutions, 13 role accounts (@tribaleduai.test)");
        scheme("PMS-ST", "demo/schemes/post-matric-st.json", "scheme.admin1.demo@tribaleduai.test");
    }

    /** Creates and submits a DEMO scheme version for review. Publishing is left to a second scheme admin (dual approval). */
    private void scheme(String code, String resource, String authorEmail) {
        if (schemes.schemeId(code).isPresent()) {
            return;
        }
        UUID author = provisioning.findUserId(authorEmail).orElseThrow();
        String document;
        try {
            document = new ClassPathResource(resource).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        UUID versionId = schemes.createFromDocument(document, author);
        schemes.submit(versionId, author);
        log.info("DEMO scheme {} submitted for review (IN_REVIEW, not published). A second scheme admin must check it against "
                + "the official guideline and approve it in Admin > Schemes.", code);
    }

    private UUID state(String code, String name) {
        jdbc.sql("INSERT INTO states (code, name, is_demo) VALUES (?, ?, true) ON CONFLICT (code) DO NOTHING").param(code).param(name).update();
        return jdbc.sql("SELECT id FROM states WHERE code = ?").param(code).query(UUID.class).single();
    }

    private UUID district(UUID stateId, String code, String name) {
        jdbc.sql("INSERT INTO districts (state_id, code, name, is_demo) VALUES (?, ?, ?, true) ON CONFLICT (state_id, code) DO NOTHING")
                .param(stateId).param(code).param(name).update();
        return jdbc.sql("SELECT id FROM districts WHERE state_id = ? AND code = ?").param(stateId).param(code).query(UUID.class).single();
    }

    private UUID institution(String code, String name, String category, UUID districtId, boolean empanelled) {
        jdbc.sql("""
                INSERT INTO institutions (code, name, category, district_id, empanelled, is_demo) VALUES (?, ?, ?, ?, ?, true)
                ON CONFLICT (code) DO NOTHING
                """).param(code).param(name).param(category).param(districtId).param(empanelled).update();
        return jdbc.sql("SELECT id FROM institutions WHERE code = ?").param(code).query(UUID.class).single();
    }

    private void account(String email, String pw, GrantSpec grant) {
        if (provisioning.findUserId(email).isEmpty()) {
            provisioning.createActiveUser(email, pw, "en", List.of(grant), true);
        }
    }
}
