package in.tribaleduai.api.scheme.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Rule DSL and configuration validation (FR-SCH-02, D-028). Pure unit tests: no Spring, no database. */
class SchemeContentValidatorTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @SuppressWarnings("unchecked")
    private static Map<String, Object> seed() throws IOException {
        try (InputStream in = SchemeContentValidatorTest.class.getResourceAsStream("/demo/schemes/post-matric-st.json")) {
            return JSON.readValue(in, Map.class);
        }
    }

    @SuppressWarnings("unchecked")
    private static SchemeContentValidator.Content content(Map<String, Object> doc) {
        Map<String, Object> v = (Map<String, Object>) doc.get("version");
        return new SchemeContentValidator.Content((String) v.get("academicYear"), LocalDate.parse((String) v.get("opensOn")),
                LocalDate.parse((String) v.get("closesOn")), (String) v.get("sourceRef"), (String) v.get("sourceUri"),
                (String) v.get("sourceChecksum"), (Map<String, Object>) v.get("config"), (Map<String, Object>) v.get("formSchema"),
                (List<Object>) v.get("documentRequirements"), (List<Object>) v.get("workflowStages"), (Map<String, Object>) v.get("rules"));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> rules(Map<String, Object> doc) {
        return (Map<String, Object>) ((Map<String, Object>) doc.get("version")).get("rules");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> rule(Map<String, Object> doc, int i) {
        return (Map<String, Object>) ((List<Object>) rules(doc).get("rules")).get(i);
    }

    private static List<String> paths(Map<String, Object> doc) {
        return SchemeContentValidator.validate(content(doc), true).stream().map(SchemeContentValidator.Issue::path).toList();
    }

    @Test
    void shippedPostMatricSeedIsValidForSubmission() throws IOException {
        assertThat(SchemeContentValidator.validate(content(seed()), true)).isEmpty();
    }

    @Test
    void seedMarksTheTopClassRuleAndParameterAsUnverified() throws IOException {
        Map<String, Object> doc = seed();
        assertThat(SchemeAdminService.countUnverifiedRules(rules(doc))).isEqualTo(1);
        assertThat(SchemeAdminService.countUnverifiedParams(rules(doc))).isEqualTo(1);
    }

    @Test
    void unknownOperatorIsRejected() throws IOException {
        Map<String, Object> doc = seed();
        rule(doc, 0).put("expression", Map.of("op", "EVAL", "code", "System.exit(0)"));
        assertThat(paths(doc)).contains("rules.rules[0].expression.op");
    }

    @Test
    void rulesMustSendUnknownFactsToReviewAndCiteASource() throws IOException {
        Map<String, Object> doc = seed();
        rule(doc, 0).put("onUnknown", "FAIL");
        rule(doc, 1).remove("source");
        rule(doc, 2).put("verification", "PROBABLY");
        assertThat(paths(doc)).contains("rules.rules[0].onUnknown", "rules.rules[1].source", "rules.rules[2].verification");
    }

    @Test
    void verifiedRuleCannotUseUnverifiedParameterAndVerifiedParameterNeedsAValue() throws IOException {
        Map<String, Object> doc = seed();
        rule(doc, 6).put("verification", "VERIFIED_FROM_SOURCE"); // PMS-R07 uses top_class_institute_codes (unverified)
        @SuppressWarnings("unchecked")
        Map<String, Object> income = (Map<String, Object>) ((Map<String, Object>) rules(doc).get("params")).get("income_ceiling_inr");
        income.put("value", null);
        assertThat(paths(doc)).contains("rules.rules[6].verification", "rules.params.income_ceiling_inr.value");
    }

    @Test
    void undefinedParameterAndBadFactNamesAreRejected() throws IOException {
        Map<String, Object> doc = seed();
        rule(doc, 2).put("expression", Map.of("op", "LTE", "left", Map.of("fact", "Income"), "right", Map.of("param", "missing_param")));
        assertThat(paths(doc)).contains("rules.rules[2].expression.left.fact", "rules.rules[2].expression");
    }

    @Test
    void deeplyNestedExpressionsAreRejected() throws IOException {
        Map<String, Object> doc = seed();
        Map<String, Object> e = Map.of("op", "EQ", "left", Map.of("fact", "a.b"), "right", Map.of("const", true));
        for (int i = 0; i < 10; i++) {
            e = Map.of("op", "NOT", "arg", e);
        }
        rule(doc, 0).put("expression", e);
        assertThat(SchemeContentValidator.validate(content(doc), true))
                .anyMatch(i -> i.message().contains("nested too deeply"));
    }

    @Test
    void stagesMustMapToApprovedRolesAndDeclareRejection() throws IOException {
        Map<String, Object> doc = seed();
        @SuppressWarnings("unchecked")
        List<Object> stages = (List<Object>) ((Map<String, Object>) doc.get("version")).get("workflowStages");
        @SuppressWarnings("unchecked")
        Map<String, Object> first = (Map<String, Object>) stages.get(0);
        first.put("role", "STATE_OFFICER");
        first.remove("canReject");
        Map<String, Object> bogus = new LinkedHashMap<>(first);
        bogus.put("code", "VILLAGE");
        stages.add(bogus);
        assertThat(paths(doc)).contains("workflowStages[0].role", "workflowStages[0].canReject", "workflowStages[3].code");
    }

    @Test
    void documentTypesAndSizesAreBounded() throws IOException {
        Map<String, Object> doc = seed();
        @SuppressWarnings("unchecked")
        Map<String, Object> d = (Map<String, Object>) ((List<Object>) ((Map<String, Object>) doc.get("version")).get("documentRequirements")).get(0);
        d.put("acceptedTypes", new ArrayList<>(List.of("application/x-msdownload")));
        d.put("maxSizeMb", 50);
        assertThat(paths(doc)).contains("documentRequirements[0].acceptedTypes", "documentRequirements[0].maxSizeMb");
    }

    @Test
    void submissionRequiresDatesAndAnHttpsSourceWithChecksum() {
        var c = new SchemeContentValidator.Content("2026-27", null, null, null, "http://example.org/x.pdf", "abc",
                Map.of(), Map.of("sections", List.of()), List.of(), List.of(), Map.of("dslVersion", "1.0", "rules", List.of()));
        assertThat(SchemeContentValidator.validate(c, false)).isEmpty(); // drafts may be incomplete
        assertThat(SchemeContentValidator.validate(c, true).stream().map(SchemeContentValidator.Issue::path))
                .contains("opensOn", "closesOn", "sourceRef", "sourceUri", "sourceChecksum", "config.summary_en",
                        "documentRequirements", "workflowStages", "formSchema.sections", "rules.rules");
    }

    @Test
    void academicYearMustBeConsecutive() {
        var c = new SchemeContentValidator.Content("2026-28", null, null, null, null, null, Map.of(), Map.of("sections", List.of()),
                List.of(), List.of(), Map.of("dslVersion", "1.0", "rules", List.of()));
        assertThat(SchemeContentValidator.validate(c, false)).extracting(SchemeContentValidator.Issue::path).containsExactly("academicYear");
    }

    @Test
    void availabilityIncludesBothBoundaryDays() {
        LocalDate opens = LocalDate.of(2026, 11, 1);
        LocalDate closes = LocalDate.of(2027, 3, 31);
        assertThat(CatalogueService.availability(opens, closes, LocalDate.of(2026, 10, 31))).isEqualTo("UPCOMING");
        assertThat(CatalogueService.availability(opens, closes, opens)).isEqualTo("OPEN");
        assertThat(CatalogueService.availability(opens, closes, closes)).isEqualTo("OPEN");
        assertThat(CatalogueService.availability(opens, closes, LocalDate.of(2027, 4, 1))).isEqualTo("CLOSED");
    }

    @Test
    void canonicalJsonIsKeyOrderIndependent() {
        Map<String, Object> a = new LinkedHashMap<>();
        a.put("b", 1);
        a.put("a", List.of(Map.of("y", 2, "x", 1)));
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("a", List.of(Map.of("x", 1, "y", 2)));
        b.put("b", 1);
        assertThat(CanonicalJson.sha256(JSON, a)).isEqualTo(CanonicalJson.sha256(JSON, b)).hasSize(64);
    }
}
