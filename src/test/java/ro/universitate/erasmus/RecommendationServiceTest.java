package ro.universitate.erasmus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ro.universitate.erasmus.dto.ProfileRequest;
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
import ro.universitate.erasmus.repository.StudyProgramRepository;
import ro.universitate.erasmus.service.DataIntegrityException;
import ro.universitate.erasmus.service.EquivalenceValidationServiceImpl;
import ro.universitate.erasmus.service.InvalidProfileException;
import ro.universitate.erasmus.service.MissingCurriculumException;
import ro.universitate.erasmus.service.NoDestinationsException;
import ro.universitate.erasmus.service.RecommendationService;
import ro.universitate.erasmus.service.RecommendationServiceImpl;

class RecommendationServiceTest {
    private static final AcademicYear YEAR = AcademicYear.of("2026-2027");

    StudyProgramRepository programs = mock(StudyProgramRepository.class);
    CourseRepository courses = mock(CourseRepository.class);
    ExchangeAgreementRepository agreements = mock(ExchangeAgreementRepository.class);
    CourseEquivalenceRepository equivalences = mock(CourseEquivalenceRepository.class);
    RecommendationService service = new RecommendationServiceImpl(
        programs, courses, agreements, equivalences, new EquivalenceValidationServiceImpl());
    University homeUniversity = university(1L, "Origine");
    Faculty faculty = faculty(2L, homeUniversity);
    StudyProgram home = program(3L, faculty, "Informatică");
    Course first = course(10L, home, 20, Semester.FIRST);
    Course second = course(11L, home, 10, Semester.FIRST);
    ProfileRequest profile = new ProfileRequest(1L, 2L, 3L, 2, "2026-2027", Semester.FIRST);

    @BeforeEach
    void prepare() {
        when(programs.findById(3L)).thenReturn(Optional.of(home));
        when(courses.findByProgramIdAndStudyYearAndAcademicYearAndSemesterOrderByCode(
            3L, 2, YEAR, Semester.FIRST)).thenReturn(List.of(first, second));
    }

    @Test
    void completePartialAndZeroAreSorted() {
        ExchangeAgreement complete = agreement(1L, "Alpină", Semester.FIRST, true);
        ExchangeAgreement partial = agreement(2L, "Baltică", Semester.FIRST, true);
        ExchangeAgreement zero = agreement(3L, "Centrală", Semester.FIRST, true);
        when(agreements.findByHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(3L, YEAR, Semester.FIRST))
            .thenReturn(List.of(zero, partial, complete));
        map(complete, pair(complete, first, hostCourse(complete, 20)),
            pair(complete, second, course(2000L, complete.getHostProgram(), 10, Semester.FIRST)));
        map(partial, pair(partial, first, hostCourse(partial, 20)));
        map(zero);
        var found = service.recommend(profile).recommendations();
        assertThat(found).extracting(RecommendationService.Recommendation::agreementId).containsExactly(1L, 2L, 3L);
        assertThat(found).extracting(RecommendationService.Recommendation::covered).containsExactly(30, 20, 0);
        assertThat(found).extracting(RecommendationService.Recommendation::status)
            .containsExactly("COMPLETĂ", "PARȚIALĂ", "FĂRĂ ECHIVALĂRI");
        assertThat(found.get(1).percentage()).isEqualByComparingTo(new BigDecimal("66.7"));
    }

    @Test
    void sameHomeCourseCannotBeCountedTwice() {
        ExchangeAgreement a = agreement(1L, "Alpină", Semester.FIRST, true);
        when(agreements.findByHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(3L, YEAR, Semester.FIRST))
            .thenReturn(List.of(a));
        map(a, pair(a, first, hostCourse(a, 20)), pair(a, first, hostCourse(a, 20)));
        assertThatThrownBy(() -> service.recommend(profile)).isInstanceOf(DataIntegrityException.class);
    }

    @Test
    void wrongProgramAndSemesterAreCorruption() {
        ExchangeAgreement a = agreement(1L, "Alpină", Semester.FIRST, true);
        when(agreements.findByHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(3L, YEAR, Semester.FIRST))
            .thenReturn(List.of(a));
        Course wrong = course(99L, a.getHostProgram(), 20, Semester.FIRST);
        map(a, pair(a, wrong, hostCourse(a, 20)));
        assertThatThrownBy(() -> service.recommend(profile)).isInstanceOf(DataIntegrityException.class);
        Course shifted = course(98L, home, 20, Semester.SECOND);
        map(a, pair(a, shifted, hostCourse(a, 20)));
        assertThatThrownBy(() -> service.recommend(profile)).isInstanceOf(DataIntegrityException.class);
    }

    @Test
    void missingCourseReferenceIsCorruption() {
        ExchangeAgreement a = agreement(1L, "Alpină", Semester.FIRST, true);
        when(agreements.findByHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(3L, YEAR, Semester.FIRST))
            .thenReturn(List.of(a));
        map(a, pair(a, first, null));
        assertThatThrownBy(() -> service.recommend(profile)).isInstanceOf(DataIntegrityException.class);
    }

    @Test
    void noCurriculumAndNoDestinationsAreDistinct() {
        when(courses.findByProgramIdAndStudyYearAndAcademicYearAndSemesterOrderByCode(
            3L, 2, YEAR, Semester.FIRST)).thenReturn(List.of());
        assertThatThrownBy(() -> service.recommend(profile)).isInstanceOf(MissingCurriculumException.class);
        when(courses.findByProgramIdAndStudyYearAndAcademicYearAndSemesterOrderByCode(
            3L, 2, YEAR, Semester.FIRST)).thenReturn(List.of(first, second));
        assertThatThrownBy(() -> service.recommend(profile)).isInstanceOf(NoDestinationsException.class);
    }

    @Test
    void manipulatedRelationshipsAreRejected() {
        ProfileRequest wrong = new ProfileRequest(999L, 2L, 3L, 2, "2026-2027", Semester.FIRST);
        assertThatThrownBy(() -> service.recommend(wrong)).isInstanceOf(InvalidProfileException.class);
        assertThatThrownBy(() -> service.recommend(new ProfileRequest(1L, 4L, 3L, 2, "2026-2027", Semester.FIRST)))
            .isInstanceOf(InvalidProfileException.class);
    }

    @Test
    void roundedHundredPercentIsStillPartial() {
        Course large = course(30L, home, 1999, Semester.FIRST);
        Course small = course(31L, home, 1, Semester.FIRST);
        when(courses.findByProgramIdAndStudyYearAndAcademicYearAndSemesterOrderByCode(
            3L, 2, YEAR, Semester.FIRST)).thenReturn(List.of(large, small));
        ExchangeAgreement a = agreement(1L, "Alpină", Semester.FIRST, true);
        when(agreements.findByHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(3L, YEAR, Semester.FIRST))
            .thenReturn(List.of(a));
        map(a, pair(a, large, hostCourse(a, 1999)));
        var result = service.recommend(profile).recommendations().getFirst();
        assertThat(result.percentage()).isEqualByComparingTo(new BigDecimal("100.0"));
        assertThat(result.status()).isEqualTo("PARȚIALĂ");
    }

    @Test
    void equivalenceForDifferentStudyYearIsIgnored() {
        ExchangeAgreement a = agreement(1L, "Alpină", Semester.FIRST, true);
        when(agreements.findByHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(3L, YEAR, Semester.FIRST))
            .thenReturn(List.of(a));
        Course older = course(40L, home, 10, Semester.FIRST);
        older.setStudyYear(3);
        map(a, pair(a, older, hostCourse(a, 10)));
        assertThat(service.recommend(profile).recommendations().getFirst().covered()).isZero();
    }

    @Test
    void compareEvaluatesRequestedAgreementDirectly() {
        ExchangeAgreement a = agreement(1L, "Alpină", Semester.FIRST, true);
        when(agreements.findByIdAndHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(1L, 3L, YEAR, Semester.FIRST))
            .thenReturn(Optional.of(a));
        map(a, pair(a, first, hostCourse(a, 20)));
        var comparison = service.compare(profile, 1L);
        assertThat(comparison.recommendation().covered()).isEqualTo(20);
        assertThat(comparison.uncovered()).isEqualTo(10);
        assertThat(comparison.rows()).hasSize(2);
    }

    private void map(ExchangeAgreement a, CourseEquivalence... pairs) {
        when(equivalences.findByAgreementId(a.getId())).thenReturn(List.of(pairs));
    }

    private University university(Long id, String name) {
        University u = new University(name, "Oraș", "Țară");
        u.setId(id);
        return u;
    }

    private Faculty faculty(Long id, University u) {
        Faculty f = new Faculty(u, "Informatică");
        f.setId(id);
        return f;
    }

    private StudyProgram program(Long id, Faculty f, String name) {
        StudyProgram p = new StudyProgram(f, name);
        p.setId(id);
        return p;
    }

    private Course course(Long id, StudyProgram p, int ects, Semester term) {
        Course c = new Course(p, "C" + id, "Curs", "Descriere", ects, 2, "2026-2027", term);
        c.setId(id);
        return c;
    }

    private ExchangeAgreement agreement(Long id, String name, Semester term, boolean active) {
        StudyProgram host = program(id + 100, faculty(id + 200, university(id + 300, name)), "Informatică");
        ExchangeAgreement a = new ExchangeAgreement(home, host, "2026-2027", term, active);
        a.setId(id);
        return a;
    }

    private Course hostCourse(ExchangeAgreement a, int ects) {
        return course(a.getId() + 1000, a.getHostProgram(), ects, Semester.FIRST);
    }

    private CourseEquivalence pair(ExchangeAgreement a, Course h, Course d) {
        return new CourseEquivalence(a, h, d, "Aceleași competențe concrete.");
    }
}
