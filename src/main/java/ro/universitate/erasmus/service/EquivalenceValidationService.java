package ro.universitate.erasmus.service;

import java.util.List;
import java.util.Map;
import ro.universitate.erasmus.entity.Course;
import ro.universitate.erasmus.entity.CourseEquivalence;
import ro.universitate.erasmus.entity.ExchangeAgreement;
import ro.universitate.erasmus.entity.StudyProgram;

/**
 * Domain validation service enforcing agreement and 1:1 equivalence invariants.
 */
public interface EquivalenceValidationService {
    void validateAgreementParties(StudyProgram home, StudyProgram host);

    void validateEquivalenceCompatibility(ExchangeAgreement agreement, Course home, Course host);

    Map<Long, CourseEquivalence> validateAndMatchEquivalences(ExchangeAgreement agreement,
                                                              List<Course> curriculum,
                                                              List<CourseEquivalence> pairs);

    List<String> collectEquivalenceErrors(ExchangeAgreement agreement, List<CourseEquivalence> pairs);
}
