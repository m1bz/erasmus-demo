package ro.universitate.erasmus.service;

import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.universitate.erasmus.dto.api.AgreementDtos;
import ro.universitate.erasmus.dto.api.EquivalenceDtos;
import ro.universitate.erasmus.entity.AcademicYear;
import ro.universitate.erasmus.entity.Course;
import ro.universitate.erasmus.entity.CourseEquivalence;
import ro.universitate.erasmus.entity.ExchangeAgreement;
import ro.universitate.erasmus.entity.StudyProgram;
import ro.universitate.erasmus.repository.CourseEquivalenceRepository;
import ro.universitate.erasmus.repository.CourseRepository;
import ro.universitate.erasmus.repository.ExchangeAgreementRepository;
import ro.universitate.erasmus.repository.StudyProgramRepository;

@Service
public class CatalogWriteServiceImpl implements CatalogWriteService {
    private final StudyProgramRepository programs;
    private final CourseRepository courses;
    private final ExchangeAgreementRepository agreements;
    private final CourseEquivalenceRepository equivalences;
    private final EquivalenceValidationService validationService;
    private final ExchangeAggregateFactory aggregateFactory;
    private final AuditService auditService;

    public CatalogWriteServiceImpl(StudyProgramRepository programs,
                                   CourseRepository courses,
                                   ExchangeAgreementRepository agreements,
                                   CourseEquivalenceRepository equivalences,
                                   EquivalenceValidationService validationService,
                                   ExchangeAggregateFactory aggregateFactory,
                                   AuditService auditService) {
        this.programs = programs;
        this.courses = courses;
        this.agreements = agreements;
        this.equivalences = equivalences;
        this.validationService = validationService;
        this.aggregateFactory = aggregateFactory;
        this.auditService = auditService;
    }

    @Override
    @Transactional
    public AgreementDtos.AgreementResponse createAgreement(AgreementDtos.CreateAgreementRequest request) {
        StudyProgram home = programs.findById(request.homeProgramId())
            .orElseThrow(() -> new ApiNotFoundException("Programul de origine nu există."));
        StudyProgram host = programs.findById(request.hostProgramId())
            .orElseThrow(() -> new ApiNotFoundException("Programul gazdă nu există."));
        AcademicYear academicYear = parseAcademicYear(request.academicYear());

        validationService.validateAgreementParties(home, host);
        if (!courses.existsByProgramIdAndAcademicYearAndSemester(home.getId(), academicYear, request.semester())
                || !courses.existsByProgramIdAndAcademicYearAndSemester(host.getId(), academicYear, request.semester())) {
            throw new ApiConflictException("Ambele programe trebuie să aibă cursuri în perioada selectată.");
        }
        if (agreements.existsByHomeProgramIdAndHostProgramIdAndAcademicYearAndSemester(
                home.getId(), host.getId(), academicYear, request.semester())) {
            throw new ApiConflictException("Parteneriatul există deja pentru această perioadă.");
        }

        ExchangeAgreement agreement = aggregateFactory.createAgreement(
            home, host, academicYear, request.semester(), request.active());
        ExchangeAgreement saved = agreements.saveAndFlush(agreement);
        auditService.record("CREATE_AGREEMENT", "ExchangeAgreement", saved.getId(),
            home.getId() + "->" + host.getId() + " " + academicYear.value() + " " + request.semester());
        return AgreementDtos.AgreementResponse.from(saved);
    }

    @Override
    @Transactional
    public AgreementDtos.AgreementResponse setAgreementActive(Long agreementId, boolean active) {
        ExchangeAgreement agreement = agreements.findById(agreementId)
            .orElseThrow(() -> new ApiNotFoundException("Parteneriatul nu există."));
        if (active) {
            agreement.activate();
        } else {
            agreement.deactivate();
        }
        ExchangeAgreement saved = agreements.saveAndFlush(agreement);
        auditService.record(active ? "ACTIVATE_AGREEMENT" : "DEACTIVATE_AGREEMENT",
            "ExchangeAgreement", saved.getId(), "active=" + active);
        return AgreementDtos.AgreementResponse.from(saved);
    }

    @Override
    @Transactional
    public EquivalenceDtos.EquivalenceResponse createEquivalence(EquivalenceDtos.CreateEquivalenceRequest request) {
        ExchangeAgreement agreement = agreements.findById(request.agreementId())
            .orElseThrow(() -> new ApiNotFoundException("Parteneriatul nu există."));
        Course home = courses.findById(request.homeCourseId())
            .orElseThrow(() -> new ApiNotFoundException("Cursul de origine nu există."));
        Course host = courses.findById(request.hostCourseId())
            .orElseThrow(() -> new ApiNotFoundException("Cursul gazdă nu există."));

        if (equivalences.existsByAgreementIdAndHomeCourseId(agreement.getId(), home.getId())
                || equivalences.existsByAgreementIdAndHostCourseId(agreement.getId(), host.getId())) {
            throw new ApiConflictException("Fiecare curs poate apărea o singură dată în echivalările parteneriatului.");
        }

        CourseEquivalence equivalence = aggregateFactory.createEquivalence(
            agreement, home, host, request.justification());
        CourseEquivalence saved = equivalences.saveAndFlush(equivalence);
        auditService.record("CREATE_EQUIVALENCE", "CourseEquivalence", saved.getId(),
            "agreement=" + agreement.getId() + " " + home.getCode() + "<->" + host.getCode());
        return EquivalenceDtos.EquivalenceResponse.from(saved);
    }

    @Override
    @Transactional
    public EquivalenceDtos.EquivalenceResponse updateEquivalence(Long equivalenceId, Long requestAgreementId,
                                                                 Long homeCourseId, Long hostCourseId,
                                                                 String justification) {
        CourseEquivalence equivalence = equivalences.findById(equivalenceId)
            .orElseThrow(() -> new ApiNotFoundException("Echivalarea nu există."));
        ExchangeAgreement agreement = equivalence.getAgreement();
        if (!Objects.equals(agreement.getId(), requestAgreementId)) {
            throw new ApiConflictException("Parteneriatul echivalării nu poate fi schimbat.");
        }
        Course home = courses.findById(homeCourseId)
            .orElseThrow(() -> new ApiNotFoundException("Cursul de origine nu există."));
        Course host = courses.findById(hostCourseId)
            .orElseThrow(() -> new ApiNotFoundException("Cursul gazdă nu există."));
        validationService.validateEquivalenceCompatibility(agreement, home, host);
        if (equivalences.existsByAgreementIdAndHomeCourseIdAndIdNot(agreement.getId(), home.getId(), equivalence.getId())
                || equivalences.existsByAgreementIdAndHostCourseIdAndIdNot(agreement.getId(), host.getId(), equivalence.getId())) {
            throw new ApiConflictException("Fiecare curs poate apărea o singură dată în echivalările parteneriatului.");
        }
        equivalence.reassign(home, host, justification.trim());
        CourseEquivalence saved = equivalences.saveAndFlush(equivalence);
        auditService.record("UPDATE_EQUIVALENCE", "CourseEquivalence", saved.getId(),
            "agreement=" + agreement.getId() + " " + home.getCode() + "<->" + host.getCode());
        return EquivalenceDtos.EquivalenceResponse.from(saved);
    }

    @Override
    @Transactional
    public void deleteEquivalence(Long equivalenceId) {
        CourseEquivalence equivalence = equivalences.findById(equivalenceId)
            .orElseThrow(() -> new ApiNotFoundException("Echivalarea nu există."));
        Long agreementId = equivalence.getAgreement().getId();
        equivalence.getAgreement().removeEquivalence(equivalence);
        equivalences.delete(equivalence);
        equivalences.flush();
        auditService.record("DELETE_EQUIVALENCE", "CourseEquivalence", equivalenceId,
            "agreement=" + agreementId);
    }

    private static AcademicYear parseAcademicYear(String raw) {
        try {
            return AcademicYear.of(raw);
        } catch (IllegalArgumentException ex) {
            throw new InvalidProfileException();
        }
    }
}
