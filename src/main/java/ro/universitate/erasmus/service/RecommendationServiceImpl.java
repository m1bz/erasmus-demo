package ro.universitate.erasmus.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.universitate.erasmus.dto.ProfileRequest;
import ro.universitate.erasmus.entity.AcademicYear;
import ro.universitate.erasmus.entity.Course;
import ro.universitate.erasmus.entity.CourseEquivalence;
import ro.universitate.erasmus.entity.ExchangeAgreement;
import ro.universitate.erasmus.entity.StudyProgram;
import ro.universitate.erasmus.entity.University;
import ro.universitate.erasmus.repository.CourseEquivalenceRepository;
import ro.universitate.erasmus.repository.CourseRepository;
import ro.universitate.erasmus.repository.ExchangeAgreementRepository;
import ro.universitate.erasmus.repository.StudyProgramRepository;

@Service
public class RecommendationServiceImpl implements RecommendationService {
    private final StudyProgramRepository programs;
    private final CourseRepository courses;
    private final ExchangeAgreementRepository agreements;
    private final CourseEquivalenceRepository equivalences;
    private final EquivalenceValidationService validationService;

    public RecommendationServiceImpl(StudyProgramRepository programs,
                                     CourseRepository courses,
                                     ExchangeAgreementRepository agreements,
                                     CourseEquivalenceRepository equivalences,
                                     EquivalenceValidationService validationService) {
        this.programs = programs;
        this.courses = courses;
        this.agreements = agreements;
        this.equivalences = equivalences;
        this.validationService = validationService;
    }

    private record Candidate(Recommendation recommendation, Map<Long, CourseEquivalence> matches) {}

    @Override
    @Transactional(readOnly = true)
    public Results recommend(ProfileRequest profile) {
        StudyProgram home = validate(profile);
        AcademicYear academicYear = parseAcademicYear(profile.academicYear());
        List<Course> curriculum = curriculum(profile, academicYear);
        int total = curriculum.stream().mapToInt(Course::getEcts).sum();
        List<ExchangeAgreement> candidates = agreements.findByHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(
            home.getId(), academicYear, profile.semester());
        if (candidates.isEmpty()) {
            throw new NoDestinationsException();
        }
        List<Candidate> results = new ArrayList<>(candidates.size());
        for (ExchangeAgreement agreement : candidates) {
            results.add(evaluateAgreement(agreement, home, academicYear, profile, curriculum, total));
        }
        results.sort(Comparator.comparingInt((Candidate c) -> c.recommendation().covered()).reversed()
            .thenComparing(c -> c.recommendation().university(), String.CASE_INSENSITIVE_ORDER)
            .thenComparing(c -> c.recommendation().program(), String.CASE_INSENSITIVE_ORDER));
        return new Results(profile, results.stream().map(Candidate::recommendation).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Comparison compare(ProfileRequest profile, Long agreementId) {
        if (agreementId == null) {
            throw new InvalidProfileException();
        }
        StudyProgram home = validate(profile);
        AcademicYear academicYear = parseAcademicYear(profile.academicYear());
        List<Course> curriculum = curriculum(profile, academicYear);
        ExchangeAgreement agreement = agreements
            .findByIdAndHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(
                agreementId, home.getId(), academicYear, profile.semester())
            .orElseThrow(() -> {
                boolean anyDestinations = !agreements
                    .findByHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(
                        home.getId(), academicYear, profile.semester())
                    .isEmpty();
                return anyDestinations ? new InvalidProfileException() : new NoDestinationsException();
            });
        int total = curriculum.stream().mapToInt(Course::getEcts).sum();
        Candidate selectedCandidate = evaluateAgreement(agreement, home, academicYear, profile, curriculum, total);
        List<ComparisonRow> rows = curriculum.stream().map(c -> {
            CourseEquivalence e = selectedCandidate.matches().get(c.getId());
            return e == null
                ? new ComparisonRow(c.getName(), c.getEcts(), "Neacoperită", null,
                    "Nu există echivalare declarată.", false)
                : new ComparisonRow(c.getName(), c.getEcts(), e.getHostCourse().getName(),
                    e.getHostCourse().getEcts(), e.getJustification(), true);
        }).toList();
        Recommendation selected = selectedCandidate.recommendation();
        return new Comparison(selected, rows, selected.total() - selected.covered());
    }

    private Candidate evaluateAgreement(ExchangeAgreement agreement, StudyProgram home,
                                        AcademicYear academicYear, ProfileRequest profile,
                                        List<Course> curriculum, int total) {
        if (agreement.getHomeProgram() == null || agreement.getHostProgram() == null
                || !agreement.isActive()
                || !Objects.equals(agreement.getHomeProgram().getId(), home.getId())
                || !Objects.equals(agreement.getAcademicYear(), academicYear)
                || agreement.getSemester() != profile.semester()) {
            throw new DataIntegrityException("Parteneriat inconsistent: " + agreement.getId());
        }
        Map<Long, CourseEquivalence> matched = validationService.validateAndMatchEquivalences(
            agreement, curriculum, equivalences.findByAgreementId(agreement.getId()));
        int covered = curriculum.stream().filter(c -> matched.containsKey(c.getId())).mapToInt(Course::getEcts).sum();
        BigDecimal percentage = BigDecimal.valueOf(covered).multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
        String status = covered == total ? "COMPLETĂ" : covered == 0 ? "FĂRĂ ECHIVALĂRI" : "PARȚIALĂ";
        StudyProgram host = agreement.getHostProgram();
        University university = host.getFaculty().getUniversity();
        return new Candidate(new Recommendation(agreement.getId(), university.getName(), host.getFaculty().getName(),
            host.getName(), university.getCountry(), university.getCity(), covered, total, percentage, status),
            matched);
    }

    private StudyProgram validate(ProfileRequest p) {
        if (p == null || p.universityId() == null || p.facultyId() == null || p.programId() == null
                || p.studyYear() == null || p.studyYear() <= 0 || p.academicYear() == null
                || p.academicYear().isBlank() || p.semester() == null) {
            throw new InvalidProfileException();
        }
        StudyProgram program = programs.findById(p.programId()).orElseThrow(InvalidProfileException::new);
        if (program.getFaculty() == null || program.getFaculty().getUniversity() == null
                || !Objects.equals(program.getFaculty().getId(), p.facultyId())
                || !Objects.equals(program.getFaculty().getUniversity().getId(), p.universityId())
                || program.getLevel() != StudyProgram.Level.BACHELOR) {
            throw new InvalidProfileException();
        }
        return program;
    }

    private List<Course> curriculum(ProfileRequest p, AcademicYear academicYear) {
        List<Course> list = courses.findByProgramIdAndStudyYearAndAcademicYearAndSemesterOrderByCode(
            p.programId(), p.studyYear(), academicYear, p.semester());
        if (list.isEmpty()) {
            throw new MissingCurriculumException();
        }
        return list;
    }

    private static AcademicYear parseAcademicYear(String raw) {
        try {
            return AcademicYear.of(raw);
        } catch (IllegalArgumentException ex) {
            throw new InvalidProfileException();
        }
    }
}
