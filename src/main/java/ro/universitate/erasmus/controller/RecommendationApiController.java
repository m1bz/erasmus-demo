package ro.universitate.erasmus.controller;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.universitate.erasmus.dto.api.AgreementDtos;
import ro.universitate.erasmus.dto.api.CatalogDtos;
import ro.universitate.erasmus.dto.api.CommonApiDtos;
import ro.universitate.erasmus.dto.api.EquivalenceDtos;
import ro.universitate.erasmus.dto.api.RecommendationDtos;
import ro.universitate.erasmus.service.CatalogReadService;
import ro.universitate.erasmus.service.CatalogWriteService;
import ro.universitate.erasmus.service.FormOptionsService;
import ro.universitate.erasmus.service.RecommendationService;

@RestController
@RequestMapping("/api/v1")
public class RecommendationApiController {
    private final FormOptionsService forms;
    private final RecommendationService recommendations;
    private final CatalogWriteService catalogWrites;
    private final CatalogReadService catalogReads;

    public RecommendationApiController(FormOptionsService forms, RecommendationService recommendations,
                                       CatalogWriteService catalogWrites, CatalogReadService catalogReads) {
        this.forms = forms;
        this.recommendations = recommendations;
        this.catalogWrites = catalogWrites;
        this.catalogReads = catalogReads;
    }

    @GetMapping("/health")
    public CommonApiDtos.HealthResponse health() {
        return new CommonApiDtos.HealthResponse("UP", "erasmus-demo");
    }

    @GetMapping("/options")
    public RecommendationDtos.OptionsResponse options(@ModelAttribute RecommendationDtos.OptionsQuery query) {
        return RecommendationDtos.OptionsResponse.from(forms.options(query.toProfileRequest()));
    }

    @GetMapping("/universities")
    public List<CatalogDtos.UniversityResponse> universities() {
        return catalogReads.universities();
    }

    @GetMapping("/programs")
    public List<CatalogDtos.ProgramResponse> programs(@ModelAttribute CatalogDtos.ProgramsQuery query) {
        return catalogReads.programs(query.universityId(), query.facultyId());
    }

    @GetMapping("/courses")
    public List<CatalogDtos.CourseResponse> courses(@Valid @ModelAttribute CatalogDtos.CoursesQuery query) {
        return catalogReads.courses(query.programId(), query.academicYear(), query.semester(), query.studyYear());
    }

    @GetMapping("/agreements")
    public List<AgreementDtos.AgreementResponse> agreements(
            @Valid @ModelAttribute AgreementDtos.AgreementsQuery query) {
        return catalogReads.agreements(query.homeProgramId(), query.academicYear(), query.semester());
    }

    @GetMapping("/agreements/{agreementId}")
    public AgreementDtos.AgreementResponse agreement(@PathVariable Long agreementId) {
        return catalogReads.agreement(agreementId);
    }

    @PatchMapping(path = "/agreements/{agreementId}/status", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AgreementDtos.AgreementResponse setAgreementActive(
            @PathVariable Long agreementId,
            @Valid @RequestBody AgreementDtos.AgreementStatusRequest request) {
        return catalogWrites.setAgreementActive(agreementId, request.active());
    }

    @GetMapping("/equivalences")
    public List<EquivalenceDtos.EquivalenceResponse> equivalences(
            @Valid @ModelAttribute EquivalenceDtos.EquivalencesQuery query) {
        return catalogReads.equivalences(query.agreementId());
    }

    @GetMapping("/equivalences/{equivalenceId}")
    public EquivalenceDtos.EquivalenceResponse equivalence(@PathVariable Long equivalenceId) {
        return catalogReads.equivalence(equivalenceId);
    }

    @PutMapping(path = "/equivalences/{equivalenceId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public EquivalenceDtos.EquivalenceResponse updateEquivalence(
            @PathVariable Long equivalenceId,
            @Valid @RequestBody EquivalenceDtos.UpdateEquivalenceRequest request) {
        return catalogWrites.updateEquivalence(equivalenceId, request.agreementId(), request.homeCourseId(),
            request.hostCourseId(), request.justification());
    }

    @DeleteMapping("/equivalences/{equivalenceId}")
    public ResponseEntity<Void> deleteEquivalence(@PathVariable Long equivalenceId) {
        catalogWrites.deleteEquivalence(equivalenceId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/recommendations")
    public RecommendationDtos.RecommendationsResponse recommendations(
            @Valid @ModelAttribute RecommendationDtos.ProfileQuery query) {
        return RecommendationDtos.RecommendationsResponse.from(recommendations.recommend(query.toProfileRequest()));
    }

    @GetMapping("/recommendations/{agreementId}/comparison")
    public RecommendationDtos.ComparisonResponse comparison(
            @PathVariable Long agreementId,
            @Valid @ModelAttribute RecommendationDtos.ProfileQuery query) {
        return RecommendationDtos.ComparisonResponse.from(
            recommendations.compare(query.toProfileRequest(), agreementId));
    }

    @PostMapping(path = "/agreements", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AgreementDtos.AgreementResponse> createAgreement(
            @Valid @RequestBody AgreementDtos.CreateAgreementRequest request) {
        var agreement = catalogWrites.createAgreement(request);
        return ResponseEntity.created(URI.create("/api/v1/agreements/" + agreement.id()))
            .body(agreement);
    }

    @PostMapping(path = "/equivalences", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EquivalenceDtos.EquivalenceResponse> createEquivalence(
            @Valid @RequestBody EquivalenceDtos.CreateEquivalenceRequest request) {
        var equivalence = catalogWrites.createEquivalence(request);
        return ResponseEntity.created(URI.create("/api/v1/equivalences/" + equivalence.id()))
            .body(equivalence);
    }
}
