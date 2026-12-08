package ro.universitate.erasmus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import ro.universitate.erasmus.entity.Semester;

public record ProfileRequest(
    @NotNull Long universityId,
    @NotNull Long facultyId,
    @NotNull Long programId,
    @NotNull @Positive Integer studyYear,
    @NotBlank @Pattern(regexp = "\\d{4}-\\d{4}") String academicYear,
    @NotNull Semester semester
) {}
