package ro.universitate.erasmus;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import ro.universitate.erasmus.seed.DataIntegrityValidator;
import ro.universitate.erasmus.service.DataIntegrityException;
import ro.universitate.erasmus.service.EquivalenceValidationServiceImpl;

class ValidatorTest {
    CourseRepository courses = mock(CourseRepository.class);
    ExchangeAgreementRepository agreements = mock(ExchangeAgreementRepository.class);
    CourseEquivalenceRepository equivalences = mock(CourseEquivalenceRepository.class);
    DataIntegrityValidator validator = new DataIntegrityValidator(
        courses, agreements, equivalences, new EquivalenceValidationServiceImpl());
    University origin = new University("Origine", "Galați", "România");
    University destination = new University("Gazdă", "Graz", "Austria");
    StudyProgram home;
    StudyProgram host;
    Course a;
    Course b;
    ExchangeAgreement agreement;

    @BeforeEach
    void prepare() {
        origin.setId(1L);
        destination.setId(2L);
        home = new StudyProgram(new Faculty(origin, "Informatică"), "Informatică");
        home.setId(1L);
        host = new StudyProgram(new Faculty(destination, "Informatică"), "Informatică");
        host.setId(2L);
        a = course(home, 1L, 30);
        b = course(host, 2L, 30);
        agreement = new ExchangeAgreement(home, host, "2026-2027", Semester.FIRST, true);
        agreement.setId(1L);
        when(courses.findAll()).thenReturn(List.of(a, b));
        when(agreements.findAll()).thenReturn(List.of(agreement));
        when(equivalences.findByAgreementId(1L)).thenReturn(List.of(pair(a, b)));
    }

    @Test
    void wrongHomeProgram() {
        Course other = course(host, 3L, 30);
        when(equivalences.findByAgreementId(1L)).thenReturn(List.of(pair(other, b)));
        assertViolation("Program de origine greșit");
    }

    @Test
    void wrongHostProgram() {
        when(equivalences.findByAgreementId(1L)).thenReturn(List.of(pair(a, a)));
        assertViolation("Program gazdă greșit");
    }

    @Test
    void wrongPeriod() {
        b.setSemester(Semester.SECOND);
        assertViolation("Perioadă greșită");
    }

    @Test
    void wrongAcademicYear() {
        b.setAcademicYearValue("2027-2028");
        assertViolation("Perioadă greșită");
    }

    @Test
    void differentCredits() {
        b.setEcts(29);
        assertViolation("ECTS diferite");
    }

    @Test
    void sameUniversity() {
        destination.setId(origin.getId());
        assertViolation("Universitatea gazdă coincide");
    }

    @Test
    void wrongCurriculumTotal() {
        a.setEcts(29);
        assertViolation("Curriculum cu 29 ECTS");
    }

    @Test
    void duplicateCourseUse() {
        when(equivalences.findByAgreementId(1L)).thenReturn(List.of(pair(a, b), pair(a, b)));
        assertViolation("folosit de două ori");
    }

    @Test
    void duplicateCourseCode() {
        Course duplicate = course(home, 3L, 30);
        duplicate.setCode(a.getCode());
        when(courses.findAll()).thenReturn(List.of(a, b, duplicate));
        assertViolation("Cod de curs duplicat");
    }

    @Test
    void duplicateAgreement() {
        ExchangeAgreement duplicate = new ExchangeAgreement(home, host, "2026-2027", Semester.FIRST, true);
        duplicate.setId(2L);
        when(agreements.findAll()).thenReturn(List.of(agreement, duplicate));
        assertViolation("Parteneriat duplicat");
    }

    @Test
    void reportsSeveralViolationsTogether() {
        destination.setId(origin.getId());
        b.setEcts(29);
        assertThatThrownBy(validator::validate).isInstanceOf(DataIntegrityException.class)
            .hasMessageContaining("Universitatea gazdă coincide")
            .hasMessageContaining("ECTS diferite")
            .hasMessageContaining("Curriculum cu 29 ECTS");
    }

    private void assertViolation(String fragment) {
        assertThatThrownBy(validator::validate).isInstanceOf(DataIntegrityException.class)
            .hasMessageContaining(fragment);
    }

    private CourseEquivalence pair(Course x, Course y) {
        return new CourseEquivalence(agreement, x, y, "Competențe comune.");
    }

    private Course course(StudyProgram p, Long id, int ects) {
        Course c = new Course(p, "C" + id, "Curs", "Descriere", ects, 2, "2026-2027", Semester.FIRST);
        c.setId(id);
        return c;
    }
}
