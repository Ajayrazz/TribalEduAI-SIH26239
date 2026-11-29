package in.tribaleduai.api.applicant.internal;

import in.tribaleduai.api.applicant.internal.ProfileDtos.HistoryEntry;
import in.tribaleduai.api.applicant.internal.ProfileDtos.ProfileUpdate;
import in.tribaleduai.api.applicant.internal.ProfileDtos.ProfileView;
import in.tribaleduai.api.applicant.internal.ProfileRepository.ProfileRow;
import in.tribaleduai.api.audit.AuditEntry;
import in.tribaleduai.api.audit.AuditService;
import in.tribaleduai.api.identity.AuthenticatedUser;
import in.tribaleduai.api.reference.ReferenceLookup;
import in.tribaleduai.api.shared.crypto.FieldEncryptor;
import in.tribaleduai.api.shared.crypto.KeyedHasher;
import in.tribaleduai.api.shared.web.ApiException;
import in.tribaleduai.api.shared.web.TraceContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Applicant profile (FR-PROF-01): encrypted DOB, masked bank reference, completeness, field-level edit history, audit. */
@Service
class ProfileService {

    /** Fields counted for completeness (common to the pilot schemes; scheme-specific fields belong to application forms). */
    static final List<String> REQUIRED = List.of("fullName", "dateOfBirth", "mobile", "addressLine", "pinCode", "stateId",
            "districtId", "stCommunity", "institutionId", "courseLevel", "courseName", "currentYearOfStudy",
            "lastExamPercentage", "annualFamilyIncomeRupees", "bankIfsc", "bankAccountLast4", "bankHolderIsApplicant",
            "aadhaarSeededDeclared");

    private final ProfileRepository repo;
    private final FieldEncryptor encryptor;
    private final KeyedHasher hasher;
    private final ReferenceLookup reference;
    private final AuditService audit;

    ProfileService(ProfileRepository repo, FieldEncryptor encryptor, KeyedHasher hasher, ReferenceLookup reference, AuditService audit) {
        this.repo = repo;
        this.encryptor = encryptor;
        this.hasher = hasher;
        this.reference = reference;
        this.audit = audit;
    }

    @Transactional
    ProfileView get(AuthenticatedUser user) {
        return view(repo.getOrCreate(user.id(), user.demo()), user.email());
    }

    @Transactional
    ProfileView update(AuthenticatedUser user, ProfileUpdate in) {
        ProfileRow current = repo.getOrCreate(user.id(), user.demo());
        if (current.rowVersion() != in.rowVersion()) {
            throw ApiException.conflict("STALE_UPDATE", "Your profile was changed elsewhere. Reload and try again.");
        }
        validateReferences(in);
        ProfileRow next = new ProfileRow(current.id(), current.userId(), current.rowVersion(), current.demo(),
                trim(in.fullName()), encryptor.encrypt(in.dateOfBirth() == null ? null : in.dateOfBirth().toString(), aad(current)),
                in.gender(), in.mobile(), trim(in.addressLine()), in.pinCode(), in.stateId(), in.districtId(), trim(in.stCommunity()),
                in.isPvtg(), in.hasDisability(), in.institutionId(), in.courseLevel(), trim(in.courseName()), in.currentYearOfStudy(),
                in.lastExamPercentage(), in.annualFamilyIncomeRupees() == null ? null : Math.multiplyExact(in.annualFamilyIncomeRupees(), 100L),
                in.bankIfsc(), in.bankAccountLast4(), in.bankHolderIsApplicant(), in.aadhaarSeededDeclared(), current.updatedAt());

        Map<String, Object> before = comparable(current);
        Map<String, Object> after = comparable(next);
        List<String> changed = new ArrayList<>();
        before.forEach((k, v) -> {
            if (!Objects.equals(v, after.get(k))) {
                changed.add(k);
            }
        });
        if (changed.isEmpty()) {
            return view(current, user.email());
        }
        if (!repo.update(next, current.rowVersion())) {
            throw ApiException.conflict("STALE_UPDATE", "Your profile was changed elsewhere. Reload and try again.");
        }
        repo.addHistory(current.id(), current.rowVersion() + 1, changed, user.id());
        audit.record(new AuditEntry(user.id(), AuditEntry.ActorType.USER, "PROFILE_UPDATED", "applicant_profile",
                current.id().toString(), String.join(",", changed), digest(before), digest(after), null, TraceContext.currentOrNew()));
        return view(repo.findByUser(user.id()).orElseThrow(), user.email());
    }

    @Transactional(readOnly = true)
    List<HistoryEntry> history(AuthenticatedUser user) {
        return repo.findByUser(user.id()).map(p -> repo.history(p.id()).stream()
                .map(h -> new HistoryEntry(h.rowVersion(), h.fields(), user.id().equals(h.changedBy()), h.changedAt())).toList())
                .orElse(List.of());
    }

    private void validateReferences(ProfileUpdate in) {
        if (in.stateId() != null && reference.state(in.stateId()).isEmpty()) {
            throw field("stateId", "Select a valid state.");
        }
        if (in.districtId() != null) {
            var d = reference.district(in.districtId()).orElseThrow(() -> field("districtId", "Select a valid district."));
            if (in.stateId() == null || !d.stateId().equals(in.stateId())) {
                throw field("districtId", "The district must belong to the selected state.");
            }
        }
        // The institution may be in another state: Post-Matric allows study outside the domicile State (SRC-001 §4, §5(iii)(a)).
        if (in.institutionId() != null && reference.institution(in.institutionId()).isEmpty()) {
            throw field("institutionId", "Select a valid institution.");
        }
        if (in.dateOfBirth() != null && in.dateOfBirth().isBefore(LocalDate.now().minusYears(80))) {
            throw field("dateOfBirth", "Enter a valid date of birth.");
        }
    }

    private ProfileView view(ProfileRow p, String email) {
        String dob = p.dobEnc() == null ? null : encryptor.decrypt(p.dobEnc(), aad(p));
        Map<String, Object> values = comparable(p);
        values.put("dateOfBirth", dob);
        List<String> missing = REQUIRED.stream().filter(f -> isBlank(values.get(f))).toList();
        int pct = (int) Math.round(100.0 * (REQUIRED.size() - missing.size()) / REQUIRED.size());
        return new ProfileView(p.id(), p.rowVersion(), email, p.demo(), p.fullName(), dob == null ? null : LocalDate.parse(dob),
                p.gender(), p.mobile(), p.addressLine(), p.pinCode(),
                p.stateId(), name(p.stateId(), id -> reference.state(id).map(s -> s.name()).orElse(null)),
                p.districtId(), name(p.districtId(), id -> reference.district(id).map(d -> d.name()).orElse(null)),
                p.stCommunity(), p.isPvtg(), p.hasDisability(),
                p.institutionId(), name(p.institutionId(), id -> reference.institution(id).map(i -> i.name()).orElse(null)),
                p.courseLevel(), p.courseName(), p.currentYearOfStudy(), p.lastExamPercentage(),
                p.incomeMinor() == null ? null : p.incomeMinor() / 100, p.bankIfsc(),
                p.bankLast4() == null ? null : "XXXXXXXX" + p.bankLast4(), p.bankHolderIsApplicant(), p.aadhaarSeededDeclared(),
                pct, missing, p.updatedAt());
    }

    /** Comparable field map (DOB decrypted) used for change detection, history and audit digests. */
    private Map<String, Object> comparable(ProfileRow p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("fullName", p.fullName());
        m.put("dateOfBirth", p.dobEnc() == null ? null : encryptor.decrypt(p.dobEnc(), aad(p)));
        m.put("gender", p.gender());
        m.put("mobile", p.mobile());
        m.put("addressLine", p.addressLine());
        m.put("pinCode", p.pinCode());
        m.put("stateId", p.stateId());
        m.put("districtId", p.districtId());
        m.put("stCommunity", p.stCommunity());
        m.put("isPvtg", p.isPvtg());
        m.put("hasDisability", p.hasDisability());
        m.put("institutionId", p.institutionId());
        m.put("courseLevel", p.courseLevel());
        m.put("courseName", p.courseName());
        m.put("currentYearOfStudy", p.currentYearOfStudy());
        m.put("lastExamPercentage", p.lastExamPercentage() == null ? null : p.lastExamPercentage().stripTrailingZeros());
        m.put("annualFamilyIncomeRupees", p.incomeMinor());
        m.put("bankIfsc", p.bankIfsc());
        m.put("bankAccountLast4", p.bankLast4());
        m.put("bankHolderIsApplicant", p.bankHolderIsApplicant());
        m.put("aadhaarSeededDeclared", p.aadhaarSeededDeclared());
        return m;
    }

    private String digest(Map<String, Object> values) {
        return hasher.hash("profile", values.toString());
    }

    private static String aad(ProfileRow p) {
        return "applicant_profiles.date_of_birth:" + p.id();
    }

    private static <T> String name(T id, Function<T, String> f) {
        return id == null ? null : f.apply(id);
    }

    private static boolean isBlank(Object v) {
        return v == null || (v instanceof String s && s.isBlank());
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static ApiException field(String name, String message) {
        return new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Please correct the highlighted fields.") {
            @Override
            public List<in.tribaleduai.api.shared.web.ApiError.FieldError> fieldErrors() {
                return List.of(new in.tribaleduai.api.shared.web.ApiError.FieldError(name, "INVALID", message));
            }
        };
    }
}
