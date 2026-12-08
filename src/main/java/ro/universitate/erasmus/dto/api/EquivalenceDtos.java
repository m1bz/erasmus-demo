package ro.universitate.erasmus.dto.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ro.universitate.erasmus.entity.CourseEquivalence;

public final class EquivalenceDtos {
    private EquivalenceDtos() {}

    public record EquivalencesQuery(@NotNull @Positive Long agreementId) {}

    public record CreateEquivalenceRequest(
        @NotNull Long agreementId,
        @NotNull Long homeCourseId,
        @NotNull Long hostCourseId,
        @NotBlank @Size(max = 700) String justification
    ) {}

    public record UpdateEquivalenceRequest(
        @NotNull Long agreementId,
        @NotNull Long homeCourseId,
        @NotNull Long hostCourseId,
        @NotBlank @Size(max = 700) String justification
    ) {}

    public record EquivalenceResponse(Long id, Long agreementId, Long homeCourseId, String homeCourse,
                                      int homeEcts, Long hostCourseId, String hostCourse, int hostEcts,
                                      String justification) {
        public static EquivalenceResponse from(CourseEquivalence equivalence) {
            return new EquivalenceResponse(equivalence.getId(), equivalence.getAgreement().getId(),
                equivalence.getHomeCourse().getId(), equivalence.getHomeCourse().getName(),
                equivalence.getHomeCourse().getEcts(), equivalence.getHostCourse().getId(),
                equivalence.getHostCourse().getName(), equivalence.getHostCourse().getEcts(),
                equivalence.getJustification());
        }
    }
}
