package in.tribaleduai.api.scheme.internal;

import in.tribaleduai.api.audit.AuditEntry;
import in.tribaleduai.api.audit.AuditService;
import in.tribaleduai.api.scheme.SchemeProvisioning;
import in.tribaleduai.api.scheme.internal.SchemeDtos.CreateSchemeRequest;
import in.tribaleduai.api.scheme.internal.SchemeDtos.Issue;
import in.tribaleduai.api.scheme.internal.SchemeDtos.Review;
import in.tribaleduai.api.scheme.internal.SchemeDtos.SchemeSummary;
import in.tribaleduai.api.scheme.internal.SchemeDtos.UpdateVersionRequest;
import in.tribaleduai.api.scheme.internal.SchemeDtos.ValidationResult;
import in.tribaleduai.api.scheme.internal.SchemeDtos.VersionSummary;
import in.tribaleduai.api.scheme.internal.SchemeDtos.VersionView;
import in.tribaleduai.api.scheme.internal.SchemeRepository.Fields;
import in.tribaleduai.api.scheme.internal.SchemeRepository.SchemeRow;
import in.tribaleduai.api.scheme.internal.SchemeRepository.VersionRow;
import in.tribaleduai.api.shared.web.ApiException;
import in.tribaleduai.api.shared.web.TraceContext;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Scheme configuration lifecycle (R§6.9, FR-SCH-02): DRAFT → IN_REVIEW → PUBLISHED → RETIRED, with dual approval —
 * the approving scheme admin can be neither the author nor the submitter — and immutable published versions (DB trigger).
 */
@Service
class SchemeAdminService implements SchemeProvisioning {

    private final SchemeRepository repo;
    private final ObjectMapper json;
    private final AuditService audit;
    private final JdbcClient jdbc;

    SchemeAdminService(SchemeRepository repo, ObjectMapper json, AuditService audit, JdbcClient jdbc) {
        this.repo = repo;
        this.json = json;
        this.audit = audit;
        this.jdbc = jdbc;
    }

    // ---------------- queries ----------------

    List<SchemeSummary> list() {
        return repo.schemes().stream().map(s -> new SchemeSummary(s.id(), s.code(), s.nameEn(), s.nameHi(), s.category(),
                s.administeredBy(), s.demo(), repo.versions(s.id()).stream()
                        .map(v -> new VersionSummary(v.id(), v.academicYear(), v.versionNo(), v.status(), v.publishedAt())).toList()))
                .toList();
    }

    VersionView view(UUID versionId) {
        VersionRow v = repo.version(versionId).orElseThrow(() -> ApiException.notFound("Scheme version"));
        SchemeRow s = repo.scheme(v.schemeId()).orElseThrow();
        Map<String, Object> rules = parseMap(v.rulesJson());
        List<SchemeContentValidator.Issue> issues = SchemeContentValidator.validate(content(v), true);
        return new VersionView(v.id(), s.id(), s.code(), s.nameEn(), s.nameHi(), v.academicYear(), v.versionNo(), v.status(),
                v.opensOn(), v.closesOn(), v.sourceRef(), v.sourceUri(), v.sourceChecksum(), parse(v.configJson()), parse(v.formSchema()),
                parse(v.documentRequirements()), parse(v.workflowStages()), rules, v.rulesHash(), v.contentHash(), v.demo(),
                email(v.createdBy()), email(v.submittedBy()), email(v.approvedBy()), v.submittedAt(), v.publishedAt(), v.retiredAt(),
                v.rowVersion(), countUnverifiedRules(rules), countUnverifiedParams(rules),
                repo.reviews(v.id()).stream().map(r -> new Review(r.action(), r.actorEmail(), r.notes(), r.actedAt())).toList(),
                result(issues));
    }

    ValidationResult validate(UUID versionId) {
        VersionRow v = repo.version(versionId).orElseThrow(() -> ApiException.notFound("Scheme version"));
        return result(SchemeContentValidator.validate(content(v), true));
    }

    // ---------------- commands ----------------

    @Transactional
    UUID createScheme(UUID actor, CreateSchemeRequest r) {
        try {
            UUID id = repo.insertScheme(r.code(), r.nameEn(), r.nameHi(), r.descriptionEn(), r.descriptionHi(), r.category(),
                    r.administeredBy(), r.ownerDepartment(), true, actor);
            audit(actor, "SCHEME_CREATED", "scheme", id, r.code());
            return id;
        } catch (DuplicateKeyException e) {
            throw ApiException.conflict("SCHEME_CODE_IN_USE", "A scheme with this code already exists.");
        }
    }

    @Transactional
    UUID createVersion(UUID actor, UUID schemeId, String academicYear, UUID copyFrom) {
        SchemeRow s = repo.scheme(schemeId).orElseThrow(() -> ApiException.notFound("Scheme"));
        Fields fields = emptyFields();
        if (copyFrom != null) {
            VersionRow src = repo.version(copyFrom).filter(v -> v.schemeId().equals(s.id()))
                    .orElseThrow(() -> ApiException.notFound("Source version"));
            fields = new Fields(src.opensOn(), src.closesOn(), src.sourceRef(), src.sourceUri(), src.sourceChecksum(), src.configJson(),
                    src.formSchema(), src.documentRequirements(), src.workflowStages(), src.rulesJson());
        }
        List<SchemeContentValidator.Issue> yearIssues = SchemeContentValidator.validate(new SchemeContentValidator.Content(
                academicYear, null, null, null, null, null, Map.of(), Map.of("sections", List.of()), List.of(), List.of(),
                Map.of("dslVersion", "1.0", "rules", List.of())), false);
        if (yearIssues.stream().anyMatch(i -> i.path().equals("academicYear"))) {
            throw new ContentInvalidException(yearIssues.stream().filter(i -> i.path().equals("academicYear")).toList());
        }
        UUID id = repo.insertVersion(s.id(), academicYear, repo.nextVersionNo(s.id(), academicYear), fields, s.demo(), actor);
        repo.addReview(id, "CREATED", actor, copyFrom == null ? null : "Copied from version " + copyFrom);
        audit(actor, "SCHEME_VERSION_CREATED", "scheme_version", id, s.code() + " " + academicYear);
        return id;
    }

    @Transactional
    VersionView updateDraft(UUID actor, UUID versionId, UpdateVersionRequest r) {
        VersionRow v = repo.version(versionId).orElseThrow(() -> ApiException.notFound("Scheme version"));
        requireStatus(v, "DRAFT", "Only drafts can be edited. Published versions are immutable: create a new version.");
        SchemeContentValidator.Content c = new SchemeContentValidator.Content(v.academicYear(), r.opensOn(), r.closesOn(),
                trim(r.sourceRef()), trim(r.sourceUri()), trim(r.sourceChecksum()), r.config(), r.formSchema(),
                r.documentRequirements(), r.workflowStages(), r.rules());
        List<SchemeContentValidator.Issue> issues = SchemeContentValidator.validate(c, false);
        if (!issues.isEmpty()) {
            throw new ContentInvalidException(issues);
        }
        Fields f = new Fields(r.opensOn(), r.closesOn(), trim(r.sourceRef()), trim(r.sourceUri()), trim(r.sourceChecksum()),
                json.writeValueAsString(r.config()), json.writeValueAsString(r.formSchema()),
                json.writeValueAsString(r.documentRequirements()), json.writeValueAsString(r.workflowStages()),
                json.writeValueAsString(r.rules()));
        if (!repo.updateDraft(versionId, r.rowVersion(), f)) {
            throw ApiException.conflict("STALE_UPDATE", "This draft was changed elsewhere. Reload and try again.");
        }
        audit(actor, "SCHEME_VERSION_UPDATED", "scheme_version", versionId, null);
        return view(versionId);
    }

    @Override
    @Transactional
    public void submit(UUID versionId, UUID actor) {
        VersionRow v = repo.version(versionId).orElseThrow(() -> ApiException.notFound("Scheme version"));
        requireStatus(v, "DRAFT", "Only drafts can be submitted for review.");
        List<SchemeContentValidator.Issue> issues = SchemeContentValidator.validate(content(v), true);
        if (!issues.isEmpty()) {
            throw new ContentInvalidException(issues);
        }
        String rulesHash = CanonicalJson.sha256(json, parseMap(v.rulesJson()));
        if (!repo.submit(versionId, actor, rulesHash)) {
            throw ApiException.conflict("STALE_UPDATE", "This version changed. Reload and try again.");
        }
        repo.addReview(versionId, "SUBMITTED", actor, null);
        audit(actor, "SCHEME_VERSION_SUBMITTED", "scheme_version", versionId, "rules_hash " + rulesHash);
    }

    @Transactional
    void returnToDraft(UUID actor, UUID versionId, String notes) {
        VersionRow v = repo.version(versionId).orElseThrow(() -> ApiException.notFound("Scheme version"));
        requireStatus(v, "IN_REVIEW", "Only versions in review can be returned.");
        requireSecondPerson(actor, v);
        if (notes == null || notes.isBlank()) {
            throw ApiException.badRequest("NOTES_REQUIRED", "Explain what must be corrected.");
        }
        repo.returnToDraft(versionId);
        repo.addReview(versionId, "RETURNED", actor, notes.trim());
        audit(actor, "SCHEME_VERSION_RETURNED", "scheme_version", versionId, notes.trim());
    }

    /** Second-person approval publishes the version and retires the previously published one for the same academic year. */
    @Transactional
    void approveAndPublish(UUID actor, UUID versionId, String notes, boolean acknowledgeUnverified) {
        VersionRow v = repo.version(versionId).orElseThrow(() -> ApiException.notFound("Scheme version"));
        requireStatus(v, "IN_REVIEW", "Only versions in review can be approved.");
        requireSecondPerson(actor, v);
        Map<String, Object> rules = parseMap(v.rulesJson());
        int unverified = countUnverifiedRules(rules) + countUnverifiedParams(rules);
        if (unverified > 0 && !acknowledgeUnverified) {
            throw ApiException.badRequest("UNVERIFIED_RULES_NOT_ACKNOWLEDGED",
                    unverified + " rule(s)/parameter(s) are marked NEEDS_VERIFICATION. Confirm you reviewed them against the source; they can never cause a FAIL.");
        }
        List<SchemeContentValidator.Issue> issues = SchemeContentValidator.validate(content(v), true);
        if (!issues.isEmpty()) {
            throw new ContentInvalidException(issues);
        }
        repo.retirePublished(v.schemeId(), v.academicYear());
        if (!repo.publish(versionId, actor, contentHash(v))) {
            throw ApiException.conflict("STALE_UPDATE", "This version changed. Reload and try again.");
        }
        repo.addReview(versionId, "PUBLISHED", actor, notes == null ? null : notes.trim());
        audit(actor, "SCHEME_VERSION_PUBLISHED", "scheme_version", versionId, unverified > 0 ? unverified + " unverified item(s) acknowledged" : null);
    }

    @Transactional
    void retire(UUID actor, UUID versionId, String notes) {
        if (!repo.retire(versionId)) {
            throw ApiException.conflict("INVALID_STATUS", "Only published versions can be retired.");
        }
        repo.addReview(versionId, "RETIRED", actor, notes);
        audit(actor, "SCHEME_VERSION_RETIRED", "scheme_version", versionId, notes);
    }

    // ---------------- SchemeProvisioning (DEMO seed) ----------------

    @Override
    public Optional<UUID> schemeId(String code) {
        return repo.schemeByCode(code).map(SchemeRow::id);
    }

    @Override
    @Transactional
    @SuppressWarnings("unchecked")
    public UUID createFromDocument(String document, UUID actor) {
        Map<String, Object> doc = parseMap(document);
        Map<String, Object> s = (Map<String, Object>) doc.get("scheme");
        Map<String, Object> v = (Map<String, Object>) doc.get("version");
        UUID schemeId = createScheme(actor, new CreateSchemeRequest((String) s.get("code"), (String) s.get("nameEn"), (String) s.get("nameHi"),
                (String) s.get("descriptionEn"), (String) s.get("descriptionHi"), (String) s.get("category"),
                (String) s.get("administeredBy"), (String) s.get("ownerDepartment")));
        UUID versionId = createVersion(actor, schemeId, (String) v.get("academicYear"), null);
        updateDraft(actor, versionId, new UpdateVersionRequest(0L, date(v.get("opensOn")), date(v.get("closesOn")),
                (String) v.get("sourceRef"), (String) v.get("sourceUri"), (String) v.get("sourceChecksum"),
                (Map<String, Object>) v.get("config"), (Map<String, Object>) v.get("formSchema"),
                (List<Object>) v.get("documentRequirements"), (List<Object>) v.get("workflowStages"), (Map<String, Object>) v.get("rules")));
        return versionId;
    }

    // ---------------- helpers ----------------

    SchemeContentValidator.Content content(VersionRow v) {
        return new SchemeContentValidator.Content(v.academicYear(), v.opensOn(), v.closesOn(), v.sourceRef(), v.sourceUri(),
                v.sourceChecksum(), parseMap(v.configJson()), parseMap(v.formSchema()), parseList(v.documentRequirements()),
                parseList(v.workflowStages()), parseMap(v.rulesJson()));
    }

    private String contentHash(VersionRow v) {
        Map<String, Object> all = new LinkedHashMap<>();
        all.put("academicYear", v.academicYear());
        all.put("opensOn", String.valueOf(v.opensOn()));
        all.put("closesOn", String.valueOf(v.closesOn()));
        all.put("source", List.of(String.valueOf(v.sourceRef()), String.valueOf(v.sourceUri()), String.valueOf(v.sourceChecksum())));
        all.put("config", parse(v.configJson()));
        all.put("formSchema", parse(v.formSchema()));
        all.put("documentRequirements", parse(v.documentRequirements()));
        all.put("workflowStages", parse(v.workflowStages()));
        all.put("rules", parse(v.rulesJson()));
        return CanonicalJson.sha256(json, all);
    }

    @SuppressWarnings("unchecked")
    static int countUnverifiedRules(Map<String, Object> rules) {
        Object list = rules.get("rules");
        if (!(list instanceof List<?> l)) return 0;
        return (int) l.stream().filter(r -> r instanceof Map<?, ?> m && "NEEDS_VERIFICATION".equals(m.get("verification"))).count();
    }

    static int countUnverifiedParams(Map<String, Object> rules) {
        Object params = rules.get("params");
        if (!(params instanceof Map<?, ?> m)) return 0;
        return (int) m.values().stream().filter(p -> p instanceof Map<?, ?> pm && "NEEDS_VERIFICATION".equals(pm.get("verification"))).count();
    }

    private void requireStatus(VersionRow v, String status, String message) {
        if (!status.equals(v.status())) {
            throw ApiException.conflict("INVALID_STATUS", message);
        }
    }

    private static void requireSecondPerson(UUID actor, VersionRow v) {
        if (actor.equals(v.submittedBy()) || actor.equals(v.createdBy())) {
            throw new ApiException(HttpStatus.CONFLICT, "SECOND_PERSON_REQUIRED",
                    "A different scheme administrator must review this version (dual approval).");
        }
    }

    private ValidationResult result(List<SchemeContentValidator.Issue> issues) {
        return new ValidationResult(issues.isEmpty(), issues.stream().map(i -> new Issue(i.path(), i.message())).toList());
    }

    private Fields emptyFields() {
        return new Fields(null, null, null, null, null, "{}", "{\"sections\": []}", "[]", "[]",
                "{\"dslVersion\": \"1.0\", \"params\": {}, \"rules\": []}");
    }

    private String email(UUID userId) {
        if (userId == null) return null;
        return jdbc.sql("SELECT email_norm FROM users WHERE id = ?").param(userId).query(String.class).optional().orElse(null);
    }

    private void audit(UUID actor, String action, String type, UUID id, String reason) {
        audit.record(new AuditEntry(actor, actor == null ? AuditEntry.ActorType.SYSTEM : AuditEntry.ActorType.USER, action, type,
                id.toString(), reason, null, null, null, TraceContext.currentOrNew()));
    }

    Object parse(String text) {
        return text == null ? null : json.readValue(text, Object.class);
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> parseMap(String text) {
        Object o = parse(text);
        return o instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    @SuppressWarnings("unchecked")
    List<Object> parseList(String text) {
        Object o = parse(text);
        return o instanceof List<?> l ? (List<Object>) l : List.of();
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static LocalDate date(Object o) {
        return o == null ? null : LocalDate.parse(o.toString());
    }

    @SuppressWarnings("unused")
    private static boolean same(Object a, Object b) {
        return Objects.equals(a, b);
    }
}
