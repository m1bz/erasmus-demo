package ro.universitate.erasmus.dto.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import ro.universitate.erasmus.entity.Course;
import ro.universitate.erasmus.entity.Faculty;
import ro.universitate.erasmus.entity.Semester;
import ro.universitate.erasmus.entity.StudyProgram;
import ro.universitate.erasmus.entity.University;

public final class CatalogDtos {
    private CatalogDtos() {}

    public record ProgramsQuery(Long universityId, Long facultyId) {}

    public record CoursesQuery(
        @NotNull @Positive Long programId,
        @Pattern(regexp = "\\d{4}-\\d{4}") String academicYear,
        Semester semester,
        @Positive Integer studyYear
    ) {}

    public record UniversityResponse(Long id, String name, String city, String country) {
        public static UniversityResponse from(University university) {
            return new UniversityResponse(university.getId(), university.getName(),
                university.getCity(), university.getCountry());
        }
    }

    public record ProgramResponse(Long id, String name, Long facultyId, String faculty,
                                  Long universityId, String university, String level) {
        public static ProgramResponse from(StudyProgram program) {
            Faculty faculty = program.getFaculty();
            University university = faculty.getUniversity();
            return new ProgramResponse(program.getId(), program.getName(), faculty.getId(), faculty.getName(),
                university.getId(), university.getName(), program.getLevel().name());
        }
    }

    public record CourseResponse(Long id, String code, String name, int ects, Long programId,
                                 String program, int studyYear, String academicYear, Semester semester) {
        public static CourseResponse from(Course course) {
            return new CourseResponse(course.getId(), course.getCode(), course.getName(), course.getEcts(),
                course.getProgram().getId(), course.getProgram().getName(), course.getStudyYear(),
                course.getAcademicYearValue(), course.getSemester());
        }
    }
}
