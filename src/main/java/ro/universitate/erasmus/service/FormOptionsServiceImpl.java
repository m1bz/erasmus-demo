package ro.universitate.erasmus.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.universitate.erasmus.dto.ProfileRequest;
import ro.universitate.erasmus.entity.Course;
import ro.universitate.erasmus.entity.Faculty;
import ro.universitate.erasmus.entity.Semester;
import ro.universitate.erasmus.entity.StudyProgram;
import ro.universitate.erasmus.entity.University;
import ro.universitate.erasmus.repository.CourseRepository;
import ro.universitate.erasmus.repository.FacultyRepository;
import ro.universitate.erasmus.repository.StudyProgramRepository;
import ro.universitate.erasmus.repository.UniversityRepository;

@Service
public class FormOptionsServiceImpl implements FormOptionsService {
    private final UniversityRepository universities;
    private final FacultyRepository faculties;
    private final StudyProgramRepository programs;
    private final CourseRepository courses;

    public FormOptionsServiceImpl(UniversityRepository universities, FacultyRepository faculties,
                                  StudyProgramRepository programs, CourseRepository courses) {
        this.universities = universities;
        this.faculties = faculties;
        this.programs = programs;
        this.courses = courses;
    }

    @Override
    @Transactional(readOnly = true)
    public Options options(ProfileRequest input) {
        List<University> origins = new ArrayList<>(universities.findOriginUniversities());
        origins.sort(Comparator.comparing(University::getName, String.CASE_INSENSITIVE_ORDER));
        Long universityId = input == null ? null : input.universityId();
        Long facultyId = input == null ? null : input.facultyId();
        Long programId = input == null ? null : input.programId();
        if (universityId != null && universities.findById(universityId).isEmpty()) {
            throw new InvalidProfileException();
        }
        if (universityId != null && origins.stream().noneMatch(u -> u.getId().equals(universityId))) {
            throw new InvalidProfileException();
        }
        Faculty selectedFaculty = facultyId == null ? null
            : faculties.findById(facultyId).orElseThrow(InvalidProfileException::new);
        StudyProgram selectedProgram = programId == null ? null
            : programs.findById(programId).orElseThrow(InvalidProfileException::new);
        if (universityId == null) {
            facultyId = null;
            programId = null;
        } else if (selectedFaculty != null && !selectedFaculty.getUniversity().getId().equals(universityId)) {
            facultyId = null;
            programId = null;
        }
        List<Faculty> facultyOptions = universityId == null ? List.of()
            : faculties.findByUniversityIdOrderByName(universityId);
        if (facultyId == null || selectedProgram != null && !selectedProgram.getFaculty().getId().equals(facultyId)) {
            programId = null;
        }
        List<StudyProgram> programOptions = facultyId == null ? List.of()
            : programs.findByFacultyIdOrderByName(facultyId);
        List<Course> existing = programId == null ? List.of()
            : courses.findCatalogCourses(programId, null, null, null);
        Integer requestedStudyYear = input == null ? null : input.studyYear();
        String requestedAcademicYear = input == null ? null : input.academicYear();
        List<Integer> studyYears = existing.stream().map(Course::getStudyYear).distinct().sorted().toList();
        Integer studyYear = studyYears.contains(requestedStudyYear) ? requestedStudyYear : null;
        List<String> academicYears = existing.stream()
            .filter(c -> studyYear == null || c.getStudyYear() == studyYear)
            .map(Course::getAcademicYearValue)
            .distinct()
            .sorted()
            .toList();
        String academicYear = academicYears.contains(requestedAcademicYear) ? requestedAcademicYear : null;
        List<Semester> semesters = existing.stream()
            .filter(c -> Objects.equals(c.getStudyYear(), studyYear)
                && Objects.equals(c.getAcademicYearValue(), academicYear))
            .map(Course::getSemester)
            .distinct()
            .sorted()
            .toList();
        Semester semester = input == null || !semesters.contains(input.semester()) ? null : input.semester();
        return new Options(origins, facultyOptions, programOptions, studyYears, academicYears, semesters,
            universityId, facultyId, programId, studyYear, academicYear, semester);
    }
}
