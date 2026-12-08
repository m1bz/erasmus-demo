package ro.universitate.erasmus.service;

import ro.universitate.erasmus.entity.AcademicYear;
import ro.universitate.erasmus.entity.Course;
import ro.universitate.erasmus.entity.CourseEquivalence;
import ro.universitate.erasmus.entity.ExchangeAgreement;
import ro.universitate.erasmus.entity.Semester;
import ro.universitate.erasmus.entity.StudyProgram;

/**
 * Aggregate entity factory building validated {@link ExchangeAgreement} and {@link CourseEquivalence} entities.
 */
public interface ExchangeAggregateFactory {
    ExchangeAgreement createAgreement(StudyProgram home, StudyProgram host,
                                      AcademicYear academicYear, Semester semester, boolean active);

    CourseEquivalence createEquivalence(ExchangeAgreement agreement, Course homeCourse,
                                        Course hostCourse, String justification);
}
