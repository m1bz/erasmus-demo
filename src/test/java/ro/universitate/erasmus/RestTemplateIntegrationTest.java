package ro.universitate.erasmus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import ro.universitate.erasmus.dto.api.AgreementDtos;
import ro.universitate.erasmus.dto.api.CatalogDtos;
import ro.universitate.erasmus.dto.api.CommonApiDtos;
import ro.universitate.erasmus.dto.api.EquivalenceDtos;
import ro.universitate.erasmus.dto.api.RecommendationDtos;
import ro.universitate.erasmus.entity.Semester;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RestTemplateIntegrationTest {
    private static final String YEAR = "2026-2027";

    @LocalServerPort int port;
    private final RestTemplate rest = new RestTemplate();

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void restTemplateExercisesCatalogRecommendationsAndErrorsOverHttp() {
        ResponseEntity<CommonApiDtos.HealthResponse> health =
            rest.getForEntity(url("/api/v1/health"), CommonApiDtos.HealthResponse.class);
        assertThat(health.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(health.getBody()).isNotNull();
        assertThat(health.getBody().status()).isEqualTo("UP");

        CatalogDtos.UniversityResponse[] universities =
            rest.getForObject(url("/api/v1/universities"), CatalogDtos.UniversityResponse[].class);
        assertThat(universities).hasSize(6);

        CatalogDtos.UniversityResponse homeUni = Arrays.stream(universities)
            .filter(u -> "Universitatea Carpaților".equals(u.name()))
            .findFirst().orElseThrow();
        CatalogDtos.UniversityResponse hostUni = Arrays.stream(universities)
            .filter(u -> "Universitatea Centrală".equals(u.name()))
            .findFirst().orElseThrow();

        CatalogDtos.ProgramResponse[] homePrograms = rest.getForObject(
            url("/api/v1/programs?universityId=" + homeUni.id()), CatalogDtos.ProgramResponse[].class);
        CatalogDtos.ProgramResponse homeProgram = Arrays.stream(homePrograms)
            .filter(p -> "Informatică".equals(p.name()))
            .findFirst().orElseThrow();
        CatalogDtos.ProgramResponse[] hostPrograms = rest.getForObject(
            url("/api/v1/programs?universityId=" + hostUni.id()), CatalogDtos.ProgramResponse[].class);
        CatalogDtos.ProgramResponse hostProgram = Arrays.stream(hostPrograms)
            .filter(p -> "Informatică".equals(p.name()))
            .findFirst().orElseThrow();

        CatalogDtos.CourseResponse[] homeCourses = rest.getForObject(
            url("/api/v1/courses?programId=" + homeProgram.id() + "&academicYear=" + YEAR + "&semester=FIRST&studyYear=2"),
            CatalogDtos.CourseResponse[].class);
        CatalogDtos.CourseResponse[] hostCourses = rest.getForObject(
            url("/api/v1/courses?programId=" + hostProgram.id() + "&academicYear=" + YEAR + "&semester=FIRST&studyYear=2"),
            CatalogDtos.CourseResponse[].class);

        ResponseEntity<AgreementDtos.AgreementResponse> createdAgreement = rest.postForEntity(
            url("/api/v1/agreements"),
            new AgreementDtos.CreateAgreementRequest(homeProgram.id(), hostProgram.id(), YEAR, Semester.FIRST, true),
            AgreementDtos.AgreementResponse.class);
        assertThat(createdAgreement.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long agreementId = createdAgreement.getBody().id();

        ResponseEntity<EquivalenceDtos.EquivalenceResponse> createdEquivalence = rest.postForEntity(
            url("/api/v1/equivalences"),
            new EquivalenceDtos.CreateEquivalenceRequest(
                agreementId, homeCourses[0].id(), hostCourses[0].id(), "Conținut comparabil."),
            EquivalenceDtos.EquivalenceResponse.class);
        assertThat(createdEquivalence.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long equivalenceId = createdEquivalence.getBody().id();

        RecommendationDtos.RecommendationsResponse recs = rest.getForObject(
            url("/api/v1/recommendations?universityId=" + homeUni.id()
                + "&facultyId=" + homeProgram.facultyId()
                + "&programId=" + homeProgram.id()
                + "&studyYear=2&academicYear=" + YEAR + "&semester=FIRST"),
            RecommendationDtos.RecommendationsResponse.class);
        assertThat(recs.recommendations())
            .anySatisfy(r -> {
                assertThat(r.agreementId()).isEqualTo(agreementId);
                assertThat(r.coveredEcts()).isEqualTo(homeCourses[0].ects());
            });

        ResponseEntity<Void> deleted = rest.exchange(
            url("/api/v1/equivalences/" + equivalenceId), HttpMethod.DELETE, HttpEntity.EMPTY, Void.class);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        assertThatThrownBy(() -> rest.getForEntity(
            url("/api/v1/equivalences/" + equivalenceId), CommonApiDtos.ErrorResponse.class))
            .isInstanceOf(HttpClientErrorException.NotFound.class)
            .satisfies(ex -> {
                CommonApiDtos.ErrorResponse error =
                    ((HttpClientErrorException.NotFound) ex).getResponseBodyAs(CommonApiDtos.ErrorResponse.class);
                assertThat(error).isNotNull();
                assertThat(error.error()).isEqualTo("RESURSĂ_INEXISTENTĂ");
            });
    }
}
