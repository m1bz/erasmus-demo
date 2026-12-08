package ro.universitate.erasmus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ro.universitate.erasmus.dto.api.AgreementDtos;
import ro.universitate.erasmus.dto.api.EquivalenceDtos;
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
import ro.universitate.erasmus.service.ApiConflictException;
import ro.universitate.erasmus.service.ApiNotFoundException;
import ro.universitate.erasmus.service.AuditService;
import ro.universitate.erasmus.service.AuditServiceImpl;
import ro.universitate.erasmus.service.CatalogWriteService;
import ro.universitate.erasmus.service.CatalogWriteServiceImpl;
import ro.universitate.erasmus.service.EquivalenceValidationService;
import ro.universitate.erasmus.service.EquivalenceValidationServiceImpl;
import ro.universitate.erasmus.service.ExchangeAggregateFactory;
import ro.universitate.erasmus.service.ExchangeAggregateFactoryImpl;

class CatalogWriteServiceTest {
    private static final AcademicYear YEAR = AcademicYear.of("2026-2027");

    StudyProgramRepository programs = mock(StudyProgramRepository.class);
    CourseRepository courses = mock(CourseRepository.class);
    ExchangeAgreementRepository agreements = mock(ExchangeAgreementRepository.class);
    CourseEquivalenceRepository equivalences = mock(CourseEquivalenceRepository.class);
    EquivalenceValidationService validationService = new EquivalenceValidationServiceImpl();
    ExchangeAggregateFactory aggregateFactory = new ExchangeAggregateFactoryImpl(validationService);
    AuditService auditService = new AuditServiceImpl();
    CatalogWriteService service = new CatalogWriteServiceImpl(
        programs, courses, agreements, equivalences, validationService, aggregateFactory, auditService);

    StudyProgram homeProgram;
    StudyProgram hostProgram;
    Course homeCourse;
    Course hostCourse;
    ExchangeAgreement agreement;

    @BeforeEach
    void prepare() {
        University homeUni = new University("Origine", "Galați", "România");
        homeUni.setId(1L);
        University hostUni = new University("Gazdă", "Graz", "Austria");
        hostUni.setId(2L);
        Faculty homeFaculty = new Faculty(homeUni, "Informatică");
        homeFaculty.setId(10L);
        Faculty hostFaculty = new Faculty(hostUni, "Informatică");
        hostFaculty.setId(20L);
        homeProgram = new StudyProgram(homeFaculty, "Informatică");
        homeProgram.setId(100L);
        hostProgram = new StudyProgram(hostFaculty, "Informatică");
        hostProgram.setId(200L);
        homeCourse = new Course(homeProgram, "INF1", "Rețele", "TCP/IP", 6, 2, YEAR, Semester.FIRST);
        homeCourse.setId(1000L);
        hostCourse = new Course(hostProgram, "INF1", "Networks", "TCP/IP", 6, 2, YEAR, Semester.FIRST);
        hostCourse.setId(2000L);
        agreement = new ExchangeAgreement(homeProgram, hostProgram, YEAR, Semester.FIRST, true);
        agreement.setId(50L);
    }

    @Test
    void createAgreementAndRecordAuditEntry() {
        when(programs.findById(100L)).thenReturn(Optional.of(homeProgram));
        when(programs.findById(200L)).thenReturn(Optional.of(hostProgram));
        when(courses.existsByProgramIdAndAcademicYearAndSemester(100L, YEAR, Semester.FIRST)).thenReturn(true);
        when(courses.existsByProgramIdAndAcademicYearAndSemester(200L, YEAR, Semester.FIRST)).thenReturn(true);
        when(agreements.saveAndFlush(any(ExchangeAgreement.class))).thenAnswer(inv -> {
            ExchangeAgreement saved = inv.getArgument(0);
            saved.setId(50L);
            return saved;
        });

        var created = service.createAgreement(
            new AgreementDtos.CreateAgreementRequest(100L, 200L, "2026-2027", Semester.FIRST, true));

        assertThat(created.id()).isEqualTo(50L);
        assertThat(created.active()).isTrue();
        assertThat(auditService.recentEntries()).hasSize(1);
        assertThat(auditService.recentEntries().getFirst().action()).isEqualTo("CREATE_AGREEMENT");
    }

    @Test
    void deleteEquivalenceRemovesFromAggregateAndRecordsAudit() {
        CourseEquivalence equivalence = new CourseEquivalence(agreement, homeCourse, hostCourse, "Competențe comune.");
        equivalence.setId(77L);
        agreement.addEquivalence(equivalence);
        when(equivalences.findById(77L)).thenReturn(Optional.of(equivalence));

        service.deleteEquivalence(77L);

        assertThat(agreement.getEquivalences()).isEmpty();
        verify(equivalences).delete(equivalence);
        assertThat(auditService.recentEntries().getFirst().action()).isEqualTo("DELETE_EQUIVALENCE");
    }

    @Test
    void updateEquivalenceRejectsAgreementChangeAndMissingResource() {
        CourseEquivalence equivalence = new CourseEquivalence(agreement, homeCourse, hostCourse, "Justificare.");
        equivalence.setId(77L);
        when(equivalences.findById(77L)).thenReturn(Optional.of(equivalence));
        when(equivalences.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateEquivalence(77L, 51L, 1000L, 2000L, "Nouă justificare."))
            .isInstanceOf(ApiConflictException.class);
        assertThatThrownBy(() -> service.createEquivalence(
            new EquivalenceDtos.CreateEquivalenceRequest(999L, 1000L, 2000L, "Justificare.")))
            .isInstanceOf(ApiNotFoundException.class);
        assertThatThrownBy(() -> service.deleteEquivalence(999L))
            .isInstanceOf(ApiNotFoundException.class);
    }
}
