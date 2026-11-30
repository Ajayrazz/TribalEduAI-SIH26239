package in.tribaleduai.api.scheme.internal;

import in.tribaleduai.api.scheme.internal.SchemeDtos.CatalogueDetail;
import in.tribaleduai.api.scheme.internal.SchemeDtos.CatalogueItem;
import in.tribaleduai.api.scheme.internal.SchemeRepository.SchemeRow;
import in.tribaleduai.api.scheme.internal.SchemeRepository.VersionRow;
import in.tribaleduai.api.shared.web.ApiException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** Public scheme catalogue (FR-SCH-01): only PUBLISHED versions; availability computed in India Standard Time. */
@Service
class CatalogueService {

    static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private final SchemeRepository repo;
    private final SchemeAdminService parser;
    private final Clock clock;

    CatalogueService(SchemeRepository repo, SchemeAdminService parser) {
        this.repo = repo;
        this.parser = parser;
        this.clock = Clock.system(IST);
    }

    List<CatalogueItem> list(String year, String category, String availability, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return repo.published().stream()
                .map(v -> item(repo.scheme(v.schemeId()).orElseThrow(), v))
                .filter(i -> year == null || year.isBlank() || i.academicYear().equals(year))
                .filter(i -> category == null || category.isBlank() || i.category().equals(category))
                .filter(i -> availability == null || availability.isBlank() || i.availability().equals(availability))
                .filter(i -> q.isEmpty() || (i.nameEn() + " " + i.nameHi() + " " + i.schemeCode() + " " + Objects.toString(i.summaryEn(), ""))
                        .toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparing(CatalogueItem::nameEn).thenComparing(CatalogueItem::academicYear, Comparator.reverseOrder()))
                .toList();
    }

    CatalogueDetail detail(String code, String year) {
        SchemeRow s = repo.schemeByCode(code).orElseThrow(() -> ApiException.notFound("Scheme"));
        List<VersionRow> published = repo.versions(s.id()).stream().filter(v -> "PUBLISHED".equals(v.status())).toList();
        VersionRow v = published.stream().filter(x -> year == null || year.isBlank() || x.academicYear().equals(year)).findFirst()
                .orElseThrow(() -> ApiException.notFound("Published scheme version"));
        return new CatalogueDetail(item(s, v), s.descriptionEn(), s.descriptionHi(), s.ownerDepartment(), parser.parse(v.configJson()),
                parser.parse(v.documentRequirements()), parser.parse(v.workflowStages()), parser.parse(v.rulesJson()),
                v.sourceRef(), v.sourceUri(), v.sourceChecksum(), v.publishedAt(), v.contentHash(),
                published.stream().filter(x -> !x.id().equals(v.id())).map(x -> item(s, x)).toList());
    }

    private CatalogueItem item(SchemeRow s, VersionRow v) {
        Map<String, Object> cfg = parser.parseMap(v.configJson());
        return new CatalogueItem(s.code(), s.nameEn(), s.nameHi(), (String) cfg.get("summary_en"), (String) cfg.get("summary_hi"),
                s.category(), s.administeredBy(), v.academicYear(), v.versionNo(), v.id(), v.opensOn(), v.closesOn(),
                availability(v.opensOn(), v.closesOn(), LocalDate.now(clock)), s.demo() || v.demo(),
                SchemeAdminService.countUnverifiedRules(parser.parseMap(v.rulesJson())), criteria(parser.parseMap(v.rulesJson())),
                cfg.get("benefits") instanceof List<?> b && !b.isEmpty() ? b.get(0) : null);
    }

    private static List<SchemeDtos.Criterion> criteria(Map<String, Object> rules) {
        if (!(rules.get("rules") instanceof List<?> list)) return List.of();
        return list.stream().filter(r -> r instanceof Map<?, ?>).map(r -> (Map<?, ?>) r)
                .map(r -> new SchemeDtos.Criterion(str(r.get("id")), str(r.get("label_en")), str(r.get("label_hi")),
                        str(r.get("severity")), str(r.get("verification"))))
                .toList();
    }

    private static String str(Object o) {
        return o == null ? null : o.toString();
    }

    static String availability(LocalDate opens, LocalDate closes, LocalDate today) {
        if (opens != null && today.isBefore(opens)) return "UPCOMING";
        if (closes != null && today.isAfter(closes)) return "CLOSED";
        return "OPEN";
    }
}
