package ro.universitate.erasmus.service;

import org.springframework.stereotype.Component;
import ro.universitate.erasmus.entity.AcademicYear;
import ro.universitate.erasmus.entity.Course;
import ro.universitate.erasmus.entity.CourseEquivalence;
import ro.universitate.erasmus.entity.ExchangeAgreement;
import ro.universitate.erasmus.entity.Semester;
import ro.universitate.erasmus.entity.StudyProgram;

@Component
public class ExchangeAggregateFactoryImpl implements ExchangeAggregateFactory {
    private final EquivalenceValidationService validator;

    public ExchangeAggregateFactoryImpl(EquivalenceValidationService validator) {
        this.validator = validator;
    }

    @Override
    public ExchangeAgreement createAgreement(StudyProgram home, StudyProgram host,
                                             AcademicYear academicYear, Semester semester, boolean active) {
        validator.validateAgreementParties(home, host);
        return new ExchangeAgreement(home, host, academicYear, semester, active);
    }

    @Override
    public CourseEquivalence createEquivalence(ExchangeAgreement agreement, Course homeCourse,
                                               Course hostCourse, String justification) {
        validator.validateEquivalenceCompatibility(agreement, homeCourse, hostCourse);
        String trimmedJustification = justification == null ? "" : justification.trim();
        if (trimmedJustification.isEmpty()) {
            throw new ApiConflictException("Justificarea echivalării nu poate fi goală.");
        }
        CourseEquivalence equivalence = new CourseEquivalence(agreement, homeCourse, hostCourse, trimmedJustification);
        agreement.addEquivalence(equivalence);
        return equivalence;
    }
}
