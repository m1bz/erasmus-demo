package ro.universitate.erasmus.seed;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import ro.universitate.erasmus.entity.AcademicYear;
import ro.universitate.erasmus.entity.Course;
import ro.universitate.erasmus.entity.ExchangeAgreement;
import ro.universitate.erasmus.entity.StudyProgram;
import ro.universitate.erasmus.repository.CourseEquivalenceRepository;
import ro.universitate.erasmus.repository.CourseRepository;
import ro.universitate.erasmus.repository.ExchangeAgreementRepository;
import ro.universitate.erasmus.service.DataIntegrityException;
import ro.universitate.erasmus.service.EquivalenceValidationService;

@Component
public class DataIntegrityValidator {
    private final CourseRepository courses;
    private final ExchangeAgreementRepository agreements;
    private final CourseEquivalenceRepository equivalences;
    private final EquivalenceValidationService equivalenceValidation;

    public DataIntegrityValidator(CourseRepository courses,
                                  ExchangeAgreementRepository agreements,
                                  CourseEquivalenceRepository equivalences,
                                  EquivalenceValidationService equivalenceValidation) {
        this.courses = courses;
        this.agreements = agreements;
        this.equivalences = equivalences;
        this.equivalenceValidation = equivalenceValidation;
    }

    public void validate() {
        List<String> errors = new ArrayList<>();
        Map<String, Integer> totals = new HashMap<>();
        Set<String> courseKeys = new HashSet<>();
        for (Course c : courses.findAll()) {
            if (c.getProgram() == null || c.getProgram().getId() == null || blank(c.getAcademicYear())
                    || blank(c.getCode()) || c.getSemester() == null || c.getStudyYear() <= 0 || c.getEcts() <= 0) {
                errors.add("Curs invalid: " + c.getId());
            } else {
                String courseKey = c.getProgram().getId() + "/" + c.getAcademicYearValue() + "/" + c.getCode();
                if (!courseKeys.add(courseKey)) {
                    errors.add("Cod de curs duplicat: " + courseKey);
                }
                totals.merge(
                    c.getProgram().getId() + "/" + c.getStudyYear() + "/" + c.getAcademicYearValue() + "/" + c.getSemester(),
                    c.getEcts(), Integer::sum);
            }
        }
        totals.forEach((key, total) -> {
            if (total != 30) {
                errors.add("Curriculum cu " + total + " ECTS: " + key);
            }
        });
        Set<String> agreementKeys = new HashSet<>();
        for (ExchangeAgreement a : agreements.findAll()) {
            Long homeProgramId = idOf(a.getHomeProgram());
            Long hostProgramId = idOf(a.getHostProgram());
            Long homeUniversityId = universityIdOf(a.getHomeProgram());
            Long hostUniversityId = universityIdOf(a.getHostProgram());
            if (homeProgramId == null || hostProgramId == null || homeUniversityId == null || hostUniversityId == null
                    || blank(a.getAcademicYear()) || a.getSemester() == null) {
                errors.add("Parteneriat incomplet: " + a.getId());
            } else {
                String key = homeProgramId + "/" + hostProgramId + "/" + a.getAcademicYearValue() + "/" + a.getSemester();
                if (!agreementKeys.add(key)) {
                    errors.add("Parteneriat duplicat: " + key);
                }
                if (homeUniversityId.equals(hostUniversityId)) {
                    errors.add("Universitatea gazdă coincide cu cea de origine: " + a.getId());
                }
            }
            if (a.getId() == null) {
                continue;
            }
            errors.addAll(equivalenceValidation.collectEquivalenceErrors(a, equivalences.findByAgreementId(a.getId())));
        }
        if (!errors.isEmpty()) {
            throw new DataIntegrityException(errors);
        }
    }

    private static Long idOf(StudyProgram program) {
        return program == null ? null : program.getId();
    }

    private static Long universityIdOf(StudyProgram program) {
        return program == null || program.getFaculty() == null || program.getFaculty().getUniversity() == null
            ? null : program.getFaculty().getUniversity().getId();
    }

    private static boolean blank(AcademicYear value) {
        return value == null || value.isBlank();
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
