package ro.universitate.erasmus.dto.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import ro.universitate.erasmus.entity.ExchangeAgreement;
import ro.universitate.erasmus.entity.Semester;

public final class AgreementDtos {
    private AgreementDtos() {}

    public record AgreementsQuery(
        Long homeProgramId,
        @Pattern(regexp = "\\d{4}-\\d{4}") String academicYear,
        Semester semester
    ) {}

    public record CreateAgreementRequest(
        @NotNull Long homeProgramId,
        @NotNull Long hostProgramId,
        @NotBlank @Pattern(regexp = "\\d{4}-\\d{4}") String academicYear,
        @NotNull Semester semester,
        @NotNull Boolean active
    ) {}

    public record AgreementStatusRequest(@NotNull Boolean active) {}

    public record AgreementResponse(Long id, Long homeProgramId, String homeProgram,
                                    Long hostProgramId, String hostProgram, String academicYear,
                                    Semester semester, boolean active) {
        public static AgreementResponse from(ExchangeAgreement agreement) {
            return new AgreementResponse(agreement.getId(), agreement.getHomeProgram().getId(),
                agreement.getHomeProgram().getName(), agreement.getHostProgram().getId(),
                agreement.getHostProgram().getName(), agreement.getAcademicYearValue(),
                agreement.getSemester(), agreement.isActive());
        }
    }
}
