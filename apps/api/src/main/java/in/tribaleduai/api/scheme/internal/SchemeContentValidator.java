package in.tribaleduai.api.scheme.internal;

import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Validates a scheme version before it can be submitted for review (FR-SCH-02, R§6.3/6.6, D-028).
 * <ul>
 *   <li>Rule DSL: only allow-listed operators, typed operands, bounded depth/size; no code, SQL or eval.</li>
 *   <li>Every rule and parameter cites its official source and carries VERIFIED_FROM_SOURCE / NEEDS_VERIFICATION.</li>
 *   <li>A VERIFIED rule may only use VERIFIED parameters with real values; an unverifiable value stays null (never guessed).</li>
 *   <li>Workflow stages map to the approved roles (Conflict 5) and declare whether they may reject (Conflict 6).</li>
 * </ul>
 * Works on plain Map/List/String/Number/Boolean trees so it does not depend on a JSON library's node API.
 */
final class SchemeContentValidator {

    record Issue(String path, String message) {}

    record Content(String academicYear, LocalDate opensOn, LocalDate closesOn, String sourceRef, String sourceUri,
                   String sourceChecksum, Map<String, Object> config, Map<String, Object> formSchema,
                   List<Object> documentRequirements, List<Object> workflowStages, Map<String, Object> rules) {}

    static final Set<String> COMPARISON = Set.of("EQ", "NEQ", "LT", "LTE", "GT", "GTE");
    static final Set<String> MEMBERSHIP = Set.of("IN", "NOT_IN");
    static final Set<String> LOGICAL = Set.of("AND", "OR");
    static final Set<String> ALL_OPS = Set.of("EQ", "NEQ", "LT", "LTE", "GT", "GTE", "IN", "NOT_IN", "AND", "OR", "NOT",
            "EXISTS", "DATE_DIFF", "RANGE", "MATCHES");
    static final Set<String> VERIFICATION = Set.of("VERIFIED_FROM_SOURCE", "NEEDS_VERIFICATION");
    static final Map<String, String> STAGE_ROLES = Map.of(
            "INSTITUTE", "INSTITUTION_VERIFIER", "UNIVERSITY", "INSTITUTION_VERIFIER", "DISTRICT", "DISTRICT_OFFICER",
            "STATE", "STATE_OFFICER", "MINISTRY", "MINISTRY_SCRUTINY_OFFICER");
    static final Set<String> FIELD_TYPES = Set.of("TEXT", "TEXTAREA", "NUMBER", "DATE", "SELECT", "BOOLEAN");
    static final Set<String> PROFILE_FIELDS = Set.of("fullName", "dateOfBirth", "gender", "mobile", "addressLine", "pinCode",
            "stateId", "districtId", "stCommunity", "isPvtg", "hasDisability", "institutionId", "courseLevel", "courseName",
            "currentYearOfStudy", "lastExamPercentage", "annualFamilyIncomeRupees", "bankIfsc", "bankHolderIsApplicant",
            "aadhaarSeededDeclared");
    static final Set<String> MIME_TYPES = Set.of("application/pdf", "image/jpeg", "image/png");
    private static final Pattern RULE_ID = Pattern.compile("^[A-Z0-9][A-Z0-9-]{2,39}$");
    private static final Pattern FACT = Pattern.compile("^[a-z][a-z_]*\\.[a-z][a-z_0-9]*$");
    private static final Pattern PARAM = Pattern.compile("^[a-z][a-z_0-9]{1,59}$");
    private static final Pattern DOC_CODE = Pattern.compile("^[A-Z][A-Z0-9_]{2,39}$");
    private static final Pattern FIELD_KEY = Pattern.compile("^[a-z][a-zA-Z0-9]{1,40}$");
    private static final int MAX_DEPTH = 8;
    private static final int MAX_NODES = 300;

    private final List<Issue> issues = new ArrayList<>();
    private int nodes;

    private SchemeContentValidator() {}

    /** Structural checks always; {@code forSubmission} adds the completeness checks required before review. */
    static List<Issue> validate(Content c, boolean forSubmission) {
        SchemeContentValidator v = new SchemeContentValidator();
        v.metadata(c, forSubmission);
        v.config(c.config(), forSubmission);
        v.documents(c.documentRequirements(), forSubmission);
        v.stages(c.workflowStages(), forSubmission);
        v.form(c.formSchema(), forSubmission);
        v.rules(c.rules(), forSubmission);
        return List.copyOf(v.issues);
    }

    // ---------------- metadata ----------------

    private void metadata(Content c, boolean submit) {
        if (c.academicYear() == null || !c.academicYear().matches("^20\\d{2}-\\d{2}$")) {
            add("academicYear", "Use the format 2026-27.");
        } else {
            int start = Integer.parseInt(c.academicYear().substring(2, 4));
            int end = Integer.parseInt(c.academicYear().substring(5, 7));
            if ((start + 1) % 100 != end) {
                add("academicYear", "The second year must follow the first (e.g. 2026-27).");
            }
        }
        if (c.opensOn() != null && c.closesOn() != null && c.opensOn().isAfter(c.closesOn())) {
            add("closesOn", "The closing date must be on or after the opening date.");
        }
        if (submit) {
            if (c.opensOn() == null) add("opensOn", "Required before review.");
            if (c.closesOn() == null) add("closesOn", "Required before review.");
            if (blank(c.sourceRef())) add("sourceRef", "Cite the policy register entry (e.g. SRC-001).");
            if (!isHttpsUrl(c.sourceUri())) add("sourceUri", "Give the official https:// URL of the guideline.");
            if (c.sourceChecksum() == null || !c.sourceChecksum().matches("^[0-9a-f]{64}$")) {
                add("sourceChecksum", "Give the SHA-256 of the official document (64 lowercase hex characters).");
            }
        }
    }

    // ---------------- config (applicant-facing summary) ----------------

    private void config(Map<String, Object> cfg, boolean submit) {
        if (cfg == null) {
            add("config", "Must be an object.");
            return;
        }
        if (submit) {
            requireText(cfg, "summary_en", "config");
            requireText(cfg, "summary_hi", "config");
        }
        List<Object> benefits = list(cfg.get("benefits"), "config.benefits", false);
        for (int i = 0; i < benefits.size(); i++) {
            String p = "config.benefits[" + i + "]";
            Map<String, Object> b = map(benefits.get(i), p);
            if (b == null) continue;
            for (String k : List.of("label_en", "label_hi", "value_en", "value_hi")) requireText(b, k, p);
            source(b.get("source"), p + ".source");
            verification(b.get("verification"), p + ".verification");
        }
        List<Object> links = list(cfg.get("links"), "config.links", false);
        for (int i = 0; i < links.size(); i++) {
            Map<String, Object> l = map(links.get(i), "config.links[" + i + "]");
            if (l == null) continue;
            requireText(l, "label_en", "config.links[" + i + "]");
            requireText(l, "label_hi", "config.links[" + i + "]");
            if (!isHttpsUrl(str(l.get("url")))) add("config.links[" + i + "].url", "Use an https:// URL.");
        }
    }

    // ---------------- documents ----------------

    private void documents(List<Object> docs, boolean submit) {
        if (docs == null) {
            add("documentRequirements", "Must be a list.");
            return;
        }
        if (submit && docs.isEmpty()) add("documentRequirements", "List the documents applicants must upload.");
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < docs.size(); i++) {
            String p = "documentRequirements[" + i + "]";
            Map<String, Object> d = map(docs.get(i), p);
            if (d == null) continue;
            String code = str(d.get("code"));
            if (code == null || !DOC_CODE.matcher(code).matches()) add(p + ".code", "Use UPPER_SNAKE_CASE (e.g. INCOME_CERTIFICATE).");
            else if (!codes.add(code)) add(p + ".code", "Duplicate document code " + code + ".");
            requireText(d, "name_en", p);
            requireText(d, "name_hi", p);
            String req = str(d.get("requirement"));
            if (!Set.of("REQUIRED", "CONDITIONAL", "OPTIONAL").contains(req)) {
                add(p + ".requirement", "Use REQUIRED, CONDITIONAL or OPTIONAL.");
            } else if ("CONDITIONAL".equals(req)) {
                requireText(d, "condition_en", p);
                requireText(d, "condition_hi", p);
            }
            List<Object> types = list(d.get("acceptedTypes"), p + ".acceptedTypes", true);
            if (types.isEmpty()) add(p + ".acceptedTypes", "List at least one file type.");
            for (Object t : types) {
                if (!MIME_TYPES.contains(t)) add(p + ".acceptedTypes", "Allowed types: " + MIME_TYPES + ".");
            }
            Number size = num(d.get("maxSizeMb"));
            if (size == null || size.doubleValue() <= 0 || size.doubleValue() > 10) add(p + ".maxSizeMb", "Use a size between 1 and 10 MB.");
            source(d.get("source"), p + ".source");
        }
    }

    // ---------------- workflow stages (Conflict 5/6) ----------------

    private void stages(List<Object> stages, boolean submit) {
        if (stages == null) {
            add("workflowStages", "Must be a list.");
            return;
        }
        if (submit && stages.isEmpty()) add("workflowStages", "Configure at least one verification stage.");
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < stages.size(); i++) {
            String p = "workflowStages[" + i + "]";
            Map<String, Object> s = map(stages.get(i), p);
            if (s == null) continue;
            String code = str(s.get("code"));
            if (!STAGE_ROLES.containsKey(code)) {
                add(p + ".code", "Use one of " + STAGE_ROLES.keySet() + ".");
            } else {
                if (!seen.add(code)) add(p + ".code", "Stage " + code + " appears twice.");
                if (!STAGE_ROLES.get(code).equals(s.get("role"))) {
                    add(p + ".role", "Stage " + code + " is handled by " + STAGE_ROLES.get(code) + ".");
                }
            }
            if (!(s.get("canReject") instanceof Boolean)) add(p + ".canReject", "State whether officers at this stage may reject (true/false).");
            requireText(s, "name_en", p);
            requireText(s, "name_hi", p);
            source(s.get("source"), p + ".source");
        }
    }

    // ---------------- form schema ----------------

    private void form(Map<String, Object> form, boolean submit) {
        if (form == null) {
            add("formSchema", "Must be an object.");
            return;
        }
        List<Object> sections = list(form.get("sections"), "formSchema.sections", true);
        if (submit && sections.isEmpty()) add("formSchema.sections", "Add at least one section.");
        Set<String> keys = new HashSet<>();
        for (int i = 0; i < sections.size(); i++) {
            String p = "formSchema.sections[" + i + "]";
            Map<String, Object> s = map(sections.get(i), p);
            if (s == null) continue;
            requireText(s, "id", p);
            requireText(s, "title_en", p);
            requireText(s, "title_hi", p);
            List<Object> fields = list(s.get("fields"), p + ".fields", true);
            for (int j = 0; j < fields.size(); j++) {
                String fp = p + ".fields[" + j + "]";
                Map<String, Object> f = map(fields.get(j), fp);
                if (f == null) continue;
                String key = str(f.get("key"));
                if (key == null || !FIELD_KEY.matcher(key).matches()) add(fp + ".key", "Use camelCase letters and digits.");
                else if (!keys.add(key)) add(fp + ".key", "Field key " + key + " is used twice.");
                String type = str(f.get("type"));
                if (!FIELD_TYPES.contains(type)) add(fp + ".type", "Use one of " + FIELD_TYPES + ".");
                requireText(f, "label_en", fp);
                requireText(f, "label_hi", fp);
                if (!(f.get("required") instanceof Boolean)) add(fp + ".required", "Use true or false.");
                if ("SELECT".equals(type)) {
                    List<Object> opts = list(f.get("options"), fp + ".options", true);
                    if (opts.isEmpty()) add(fp + ".options", "A SELECT field needs options.");
                    for (int k = 0; k < opts.size(); k++) {
                        Map<String, Object> o = map(opts.get(k), fp + ".options[" + k + "]");
                        if (o == null) continue;
                        requireText(o, "value", fp + ".options[" + k + "]");
                        requireText(o, "label_en", fp + ".options[" + k + "]");
                        requireText(o, "label_hi", fp + ".options[" + k + "]");
                    }
                }
                Object pf = f.get("profileField");
                if (pf != null && !PROFILE_FIELDS.contains(pf)) add(fp + ".profileField", "Unknown profile field " + pf + ".");
                Object fact = f.get("fact");
                if (fact != null && !(fact instanceof String fs && FACT.matcher(fs).matches())) {
                    add(fp + ".fact", "Use namespace.name (e.g. household.annual_income_inr).");
                }
            }
        }
    }

    // ---------------- rules (eligibility DSL) ----------------

    private void rules(Map<String, Object> rs, boolean submit) {
        if (rs == null) {
            add("rules", "Must be an object.");
            return;
        }
        if (!"1.0".equals(rs.get("dslVersion"))) add("rules.dslVersion", "Use dslVersion \"1.0\".");
        Map<String, Object> params = rs.get("params") == null ? Map.of() : map(rs.get("params"), "rules.params");
        if (params == null) params = Map.of();
        for (Map.Entry<String, Object> e : params.entrySet()) {
            String p = "rules.params." + e.getKey();
            if (!PARAM.matcher(e.getKey()).matches()) add(p, "Use snake_case parameter names.");
            Map<String, Object> pv = map(e.getValue(), p);
            if (pv == null) continue;
            String ver = str(pv.get("verification"));
            verification(ver, p + ".verification");
            if ("VERIFIED_FROM_SOURCE".equals(ver) && pv.get("value") == null) {
                add(p + ".value", "A verified parameter needs its value from the source.");
            }
            source(pv.get("source"), p + ".source");
        }
        List<Object> rules = list(rs.get("rules"), "rules.rules", true);
        if (submit && rules.isEmpty()) add("rules.rules", "Add at least one eligibility rule.");
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < rules.size(); i++) {
            String p = "rules.rules[" + i + "]";
            Map<String, Object> r = map(rules.get(i), p);
            if (r == null) continue;
            String id = str(r.get("id"));
            if (id == null || !RULE_ID.matcher(id).matches()) add(p + ".id", "Use an id like PMS-R01.");
            else if (!ids.add(id)) add(p + ".id", "Rule id " + id + " is used twice.");
            requireText(r, "label_en", p);
            requireText(r, "label_hi", p);
            if (!Set.of("MANDATORY", "ADVISORY").contains(r.get("severity"))) add(p + ".severity", "Use MANDATORY or ADVISORY.");
            if (!"NEEDS_REVIEW".equals(r.get("onUnknown"))) {
                add(p + ".onUnknown", "Missing or uncertain facts must lead to NEEDS_REVIEW (FR-ELG-02).");
            }
            String ver = str(r.get("verification"));
            verification(ver, p + ".verification");
            source(r.get("source"), p + ".source");
            nodes = 0;
            Set<String> usedParams = new HashSet<>();
            expression(r.get("expression"), p + ".expression", 1, usedParams);
            for (String up : usedParams) {
                Map<String, Object> pv = params.get(up) instanceof Map<?, ?> m ? castMap(m) : null;
                if (pv == null) {
                    add(p + ".expression", "Parameter " + up + " is not defined in rules.params.");
                } else if ("VERIFIED_FROM_SOURCE".equals(ver) && !"VERIFIED_FROM_SOURCE".equals(pv.get("verification"))) {
                    add(p + ".verification", "A verified rule cannot use the unverified parameter " + up + ".");
                }
            }
        }
    }

    private void expression(Object node, String p, int depth, Set<String> params) {
        if (++nodes > MAX_NODES) {
            add(p, "Expression is too large.");
            return;
        }
        if (depth > MAX_DEPTH) {
            add(p, "Expression is nested too deeply (max " + MAX_DEPTH + ").");
            return;
        }
        Map<String, Object> e = map(node, p);
        if (e == null) return;
        String op = str(e.get("op"));
        if (op == null || !ALL_OPS.contains(op)) {
            add(p + ".op", "Unsupported operator " + op + ". Allowed: " + ALL_OPS + ".");
            return;
        }
        if (COMPARISON.contains(op) || MEMBERSHIP.contains(op)) {
            operand(e.get("left"), p + ".left", depth, params);
            operand(e.get("right"), p + ".right", depth, params);
            if (MEMBERSHIP.contains(op) && e.get("right") instanceof Map<?, ?> right && right.containsKey("const")
                    && !(right.get("const") instanceof List)) {
                add(p + ".right", op + " needs a list on the right.");
            }
        } else if (LOGICAL.contains(op)) {
            List<Object> args = list(e.get("args"), p + ".args", true);
            if (args.size() < 2) add(p + ".args", op + " needs at least two arguments.");
            for (int i = 0; i < args.size(); i++) expression(args.get(i), p + ".args[" + i + "]", depth + 1, params);
        } else if ("NOT".equals(op)) {
            expression(e.get("arg"), p + ".arg", depth + 1, params);
        } else if ("EXISTS".equals(op)) {
            fact(e.get("fact"), p + ".fact");
        } else if ("DATE_DIFF".equals(op)) {
            operand(e.get("from"), p + ".from", depth, params);
            operand(e.get("to"), p + ".to", depth, params);
            if (!Set.of("YEARS", "MONTHS", "DAYS").contains(e.get("unit"))) add(p + ".unit", "Use YEARS, MONTHS or DAYS.");
        } else if ("RANGE".equals(op)) {
            operand(e.get("value"), p + ".value", depth, params);
            operand(e.get("min"), p + ".min", depth, params);
            operand(e.get("max"), p + ".max", depth, params);
            if (!(e.get("inclusive") instanceof Boolean)) add(p + ".inclusive", "Declare inclusive true/false.");
        } else if ("MATCHES".equals(op)) {
            fact(e.get("fact"), p + ".fact");
            String pattern = str(e.get("pattern"));
            if (pattern == null || pattern.length() > 100 || pattern.matches(".*\\)[*+{].*") || pattern.matches(".*[*+]\\)?[*+].*")) {
                add(p + ".pattern", "Use a short pattern without nested quantifiers.");
            } else {
                try {
                    Pattern.compile(pattern);
                } catch (PatternSyntaxException ex) {
                    add(p + ".pattern", "Invalid pattern.");
                }
            }
        }
    }

    private void operand(Object node, String p, int depth, Set<String> params) {
        Map<String, Object> o = map(node, p);
        if (o == null) return;
        if (o.containsKey("fact")) {
            fact(o.get("fact"), p + ".fact");
        } else if (o.containsKey("param")) {
            String name = str(o.get("param"));
            if (name == null || !PARAM.matcher(name).matches()) add(p + ".param", "Invalid parameter name.");
            else params.add(name);
        } else if (o.containsKey("const")) {
            Object v = o.get("const");
            if (!(v == null || v instanceof String || v instanceof Number || v instanceof Boolean || v instanceof List)) {
                add(p + ".const", "Constants must be text, number, boolean or a list.");
            }
        } else if (o.containsKey("op")) {
            if (!"DATE_DIFF".equals(o.get("op"))) add(p + ".op", "Only DATE_DIFF can be used as a value.");
            expression(o, p, depth + 1, params);
        } else {
            add(p, "An operand must be {fact}, {param}, {const} or a DATE_DIFF.");
        }
    }

    private void fact(Object f, String p) {
        if (!(f instanceof String s) || !FACT.matcher(s).matches()) add(p, "Use namespace.name (e.g. household.annual_income_inr).");
    }

    // ---------------- helpers ----------------

    private void source(Object node, String p) {
        Map<String, Object> s = map(node, p);
        if (s == null) return;
        if (blank(str(s.get("ref")))) add(p + ".ref", "Cite the policy register id (e.g. SRC-001).");
        if (blank(str(s.get("section"))) && blank(str(s.get("page")))) add(p, "Cite the section or page.");
    }

    private void verification(Object v, String p) {
        if (!VERIFICATION.contains(v)) add(p, "Use VERIFIED_FROM_SOURCE or NEEDS_VERIFICATION.");
    }

    private void requireText(Map<String, Object> m, String key, String p) {
        if (blank(str(m.get(key)))) add(p + "." + key, "Required.");
    }

    private Map<String, Object> map(Object node, String p) {
        if (node instanceof Map<?, ?> m) return castMap(m);
        add(p, "Must be an object.");
        return null;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Map<?, ?> m) {
        return (Map<String, Object>) m;
    }

    @SuppressWarnings("unchecked")
    private List<Object> list(Object node, String p, boolean required) {
        if (node instanceof List<?> l) return (List<Object>) l;
        if (node != null || required) add(p, "Must be a list.");
        return List.of();
    }

    private static String str(Object o) {
        return o instanceof String s ? s : o == null ? null : o.toString();
    }

    private static Number num(Object o) {
        return o instanceof Number n ? n : null;
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static boolean isHttpsUrl(String s) {
        if (s == null) return false;
        try {
            URI u = URI.create(s);
            return "https".equals(u.getScheme()) && u.getHost() != null;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private void add(String path, String message) {
        issues.add(new Issue(path, message));
    }
}
