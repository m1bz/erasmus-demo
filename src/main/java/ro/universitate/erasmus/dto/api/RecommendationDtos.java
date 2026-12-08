package ro.universitate.erasmus.dto.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import ro.universitate.erasmus.dto.ProfileRequest;
import ro.universitate.erasmus.entity.Semester;
import ro.universitate.erasmus.service.FormOptionsService;
import ro.universitate.erasmus.service.RecommendationService;

public final class RecommendationDtos {
    private RecommendationDtos() {}

    public record ProfileQuery(
        @NotNull Long universityId,
        @NotNull Long facultyId,
        @NotNull Long programId,
        @NotNull @Positive Integer studyYear,
        @NotBlank @Pattern(regexp = "\\d{4}-\\d{4}") String academicYear,
        @NotNull Semester semester
    ) {
        public ProfileRequest toProfileRequest() {
            return new ProfileRequest(universityId, facultyId, programId, studyYear, academicYear, semester);
        }
    }

    public record OptionsQuery(Long universityId, Long facultyId, Long programId,
                               Integer studyYear, String academicYear, Semester semester) {
        public ProfileRequest toProfileRequest() {
            return new ProfileRequest(universityId, facultyId, programId, studyYear, academicYear, semester);
        }
    }

    public record UniversityOption(Long id, String name, String city, String country) {}

    public record FacultyOption(Long id, String name, Long universityId) {}

    public record ProgramOption(Long id, String name, Long facultyId, String level) {}

    public record SemesterOption(String value, String label) {}

    public record OptionsResponse(List<UniversityOption> universities, List<FacultyOption> faculties,
                                  List<ProgramOption> programs, List<Integer> studyYears,
                                  List<String> academicYears, List<SemesterOption> semesters,
                                  Long universityId, Long facultyId, Long programId, Integer studyYear,
                                  String academicYear, Semester semester) {
        public static OptionsResponse from(FormOptionsService.Options options) {
            return new OptionsResponse(
                options.universities().stream()
                    .map(u -> new UniversityOption(u.getId(), u.getName(), u.getCity(), u.getCountry())).toList(),
                options.faculties().stream()
                    .map(f -> new FacultyOption(f.getId(), f.getName(), f.getUniversity().getId())).toList(),
                options.programs().stream()
                    .map(p -> new ProgramOption(p.getId(), p.getName(), p.getFaculty().getId(), p.getLevel().name()))
                    .toList(),
                options.studyYears(), options.academicYears(),
                options.semesters().stream().map(s -> new SemesterOption(s.name(), s.getLabel())).toList(),
                options.universityId(), options.facultyId(), options.programId(), options.studyYear(),
                options.academicYear(), options.semester());
        }
    }

    public record RecommendationResponse(Long agreementId, String university, String faculty, String program,
                                         String country, String city, int coveredEcts, int totalEcts,
                                         BigDecimal percentage, String status) {
        public static RecommendationResponse from(RecommendationService.Recommendation value) {
            return new RecommendationResponse(value.agreementId(), value.university(), value.faculty(), value.program(),
                value.country(), value.city(), value.covered(), value.total(), value.percentage(), value.status());
        }
    }

    public record RecommendationsResponse(ProfileRequest profile, List<RecommendationResponse> recommendations) {
        public static RecommendationsResponse from(RecommendationService.Results results) {
            return new RecommendationsResponse(results.profile(),
                results.recommendations().stream().map(RecommendationResponse::from).toList());
        }
    }

    public record ComparisonRowResponse(String homeCourse, int homeEcts, String hostCourse, Integer hostEcts,
                                        String justification, boolean covered) {
        public static ComparisonRowResponse from(RecommendationService.ComparisonRow row) {
            return new ComparisonRowResponse(row.homeCourse(), row.homeEcts(), row.hostCourse(), row.hostEcts(),
                row.justification(), row.covered());
        }
    }

    public record ComparisonResponse(RecommendationResponse recommendation, List<ComparisonRowResponse> rows,
                                     int uncoveredEcts) {
        public static ComparisonResponse from(RecommendationService.Comparison comparison) {
            return new ComparisonResponse(RecommendationResponse.from(comparison.recommendation()),
                comparison.rows().stream().map(ComparisonRowResponse::from).toList(), comparison.uncovered());
        }
    }
}
