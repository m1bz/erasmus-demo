package ro.universitate.erasmus.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.universitate.erasmus.dto.api.AgreementDtos;
import ro.universitate.erasmus.dto.api.CatalogDtos;
import ro.universitate.erasmus.dto.api.EquivalenceDtos;
import ro.universitate.erasmus.entity.AcademicYear;
import ro.universitate.erasmus.entity.Semester;
import ro.universitate.erasmus.repository.CourseEquivalenceRepository;
import ro.universitate.erasmus.repository.CourseRepository;
import ro.universitate.erasmus.repository.ExchangeAgreementRepository;
import ro.universitate.erasmus.repository.StudyProgramRepository;
import ro.universitate.erasmus.repository.UniversityRepository;

@Service
@Transactional(readOnly = true)
public class CatalogReadServiceImpl implements CatalogReadService {
    private final UniversityRepository universities;
    private final StudyProgramRepository programs;
    private final CourseRepository courses;
    private final ExchangeAgreementRepository agreements;
    private final CourseEquivalenceRepository equivalences;

    public CatalogReadServiceImpl(UniversityRepository universities, StudyProgramRepository programs,
                                  CourseRepository courses, ExchangeAgreementRepository agreements,
                                  CourseEquivalenceRepository equivalences) {
        this.universities = universities;
        this.programs = programs;
        this.courses = courses;
        this.agreements = agreements;
        this.equivalences = equivalences;
    }

    @Override
    public List<CatalogDtos.UniversityResponse> universities() {
        return universities.findAllByOrderByNameAsc().stream()
            .map(CatalogDtos.UniversityResponse::from).toList();
    }

    @Override
    public List<CatalogDtos.ProgramResponse> programs(Long universityId, Long facultyId) {
        return programs.findCatalogPrograms(universityId, facultyId).stream()
            .map(CatalogDtos.ProgramResponse::from).toList();
    }

    @Override
    public List<CatalogDtos.CourseResponse> courses(Long programId, String academicYear,
                                                    Semester semester, Integer studyYear) {
        return courses.findCatalogCourses(programId, parseAcademicYear(academicYear), semester, studyYear).stream()
            .map(CatalogDtos.CourseResponse::from).toList();
    }

    @Override
    public List<AgreementDtos.AgreementResponse> agreements(Long homeProgramId, String academicYear, Semester semester) {
        return agreements.findCatalogAgreements(homeProgramId, parseAcademicYear(academicYear), semester).stream()
            .map(AgreementDtos.AgreementResponse::from).toList();
    }

    @Override
    public AgreementDtos.AgreementResponse agreement(Long id) {
        return agreements.findById(id)
            .map(AgreementDtos.AgreementResponse::from)
            .orElseThrow(() -> new ApiNotFoundException("Parteneriatul nu există."));
    }

    @Override
    public List<EquivalenceDtos.EquivalenceResponse> equivalences(Long agreementId) {
        return equivalences.findCatalogEquivalences(agreementId).stream()
            .map(EquivalenceDtos.EquivalenceResponse::from).toList();
    }

    @Override
    public EquivalenceDtos.EquivalenceResponse equivalence(Long id) {
        return equivalences.findById(id)
            .map(EquivalenceDtos.EquivalenceResponse::from)
            .orElseThrow(() -> new ApiNotFoundException("Echivalarea nu există."));
    }

    private static AcademicYear parseAcademicYear(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            return AcademicYear.of(raw);
        } catch (IllegalArgumentException ex) {
            throw new InvalidProfileException();
        }
    }
}
