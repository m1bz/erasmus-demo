package ro.universitate.erasmus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import ro.universitate.erasmus.entity.AcademicYear;
import ro.universitate.erasmus.entity.Course;
import ro.universitate.erasmus.entity.CourseEquivalence;
import ro.universitate.erasmus.entity.ExchangeAgreement;
import ro.universitate.erasmus.entity.Faculty;
import ro.universitate.erasmus.entity.Semester;
import ro.universitate.erasmus.entity.StudyProgram;
import ro.universitate.erasmus.entity.University;
import ro.universitate.erasmus.repository.CourseEquivalenceRepository;
import ro.universitate.erasmus.repository.CourseRepository;
import ro.universitate.erasmus.repository.ExchangeAgreementRepository;
import ro.universitate.erasmus.repository.FacultyRepository;
import ro.universitate.erasmus.repository.StudyProgramRepository;
import ro.universitate.erasmus.repository.UniversityRepository;

@DataJpaTest
@ActiveProfiles("test")
class RepositoryIntegrationTest {
    private static final AcademicYear YEAR = AcademicYear.of("2026-2027");

    @Autowired EntityManager entityManager;
    @Autowired UniversityRepository universities;
    @Autowired FacultyRepository faculties;
    @Autowired StudyProgramRepository programs;
    @Autowired CourseRepository courses;
    @Autowired ExchangeAgreementRepository agreements;
    @Autowired CourseEquivalenceRepository equivalences;

    @Test
    void repositoriesPersistAuditTimestampsAndSupportCustomQueries() {
        University homeUni = universities.saveAndFlush(new University("Universitatea Alfa", "Iași", "România"));
        University hostUni = universities.saveAndFlush(new University("Universitatea Beta", "Viena", "Austria"));
        assertThat(homeUni.getCreatedAt()).isNotNull();
        assertThat(homeUni.getUpdatedAt()).isNotNull();

        Faculty homeFaculty = faculties.saveAndFlush(new Faculty(homeUni, "Informatică"));
        Faculty hostFaculty = faculties.saveAndFlush(new Faculty(hostUni, "Informatică"));
        StudyProgram homeProgram = programs.saveAndFlush(new StudyProgram(homeFaculty, "Informatică"));
        StudyProgram hostProgram = programs.saveAndFlush(new StudyProgram(hostFaculty, "Informatică"));

        Course homeCourse = courses.saveAndFlush(new Course(
            homeProgram, "INF2-1", "Algoritmi", "Descriere algoritmi.", 6, 2, YEAR, Semester.FIRST));
        Course hostCourse = courses.saveAndFlush(new Course(
            hostProgram, "INF2-1", "Algorithms", "Algorithms description.", 6, 2, YEAR, Semester.FIRST));

        ExchangeAgreement agreement = agreements.saveAndFlush(
            new ExchangeAgreement(homeProgram, hostProgram, YEAR, Semester.FIRST, true));
        assertThat(agreement.getCreatedAt()).isNotNull();
        assertThat(agreement.getAcademicYear()).isEqualTo(YEAR);

        CourseEquivalence equivalence = equivalences.saveAndFlush(
            new CourseEquivalence(agreement, homeCourse, hostCourse, "Aceleași rezultate de învățare."));
        assertThat(equivalence.getCreatedAt()).isNotNull();

        entityManager.clear();

        assertThat(universities.findOriginUniversities())
            .extracting(University::getName).containsExactly("Universitatea Alfa");
        assertThat(faculties.findByUniversityIdOrderByName(homeUni.getId())).hasSize(1);
        assertThat(programs.findCatalogPrograms(homeUni.getId(), null)).hasSize(1);
        assertThat(courses.findCatalogCourses(homeProgram.getId(), YEAR, Semester.FIRST, 2)).hasSize(1);
        assertThat(agreements.findByIdAndHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(
            agreement.getId(), homeProgram.getId(), YEAR, Semester.FIRST)).isPresent();
        assertThat(equivalences.findCatalogEquivalences(agreement.getId())).hasSize(1);
        assertThat(equivalences.existsByAgreementIdAndHomeCourseId(agreement.getId(), homeCourse.getId())).isTrue();
    }

    @Test
    void databaseRejectsDuplicateEquivalenceForSameHomeCourse() {
        University homeUni = universities.saveAndFlush(new University("Universitatea Unu", "Cluj", "România"));
        University hostUni = universities.saveAndFlush(new University("Universitatea Doi", "Praga", "Cehia"));
        StudyProgram homeProgram = programs.saveAndFlush(new StudyProgram(
            faculties.saveAndFlush(new Faculty(homeUni, "F1")), "Informatică"));
        StudyProgram hostProgram = programs.saveAndFlush(new StudyProgram(
            faculties.saveAndFlush(new Faculty(hostUni, "F2")), "Informatică"));
        Course homeCourse = courses.saveAndFlush(new Course(
            homeProgram, "C1", "Baze de date", "SQL", 5, 2, YEAR, Semester.FIRST));
        Course hostA = courses.saveAndFlush(new Course(
            hostProgram, "H1", "Databases", "SQL", 5, 2, YEAR, Semester.FIRST));
        Course hostB = courses.saveAndFlush(new Course(
            hostProgram, "H2", "Data Systems", "SQL", 5, 2, YEAR, Semester.FIRST));
        ExchangeAgreement agreement = agreements.saveAndFlush(
            new ExchangeAgreement(homeProgram, hostProgram, YEAR, Semester.FIRST, true));

        equivalences.saveAndFlush(new CourseEquivalence(agreement, homeCourse, hostA, "Justificare 1."));
        assertThatThrownBy(() -> equivalences.saveAndFlush(
            new CourseEquivalence(agreement, homeCourse, hostB, "Justificare 2.")))
            .isInstanceOf(DataIntegrityViolationException.class);
    }
}
