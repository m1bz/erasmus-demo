package ro.universitate.erasmus.service;

import java.math.BigDecimal;
import java.util.List;
import ro.universitate.erasmus.dto.ProfileRequest;

/**
 * Computation and workflow service evaluating ECTS coverage and course comparisons across partner universities.
 */
public interface RecommendationService {
    record Recommendation(Long agreementId, String university, String faculty, String program,
                          String country, String city, int covered, int total,
                          BigDecimal percentage, String status) {}

    record Results(ProfileRequest profile, List<Recommendation> recommendations) {}

    record ComparisonRow(String homeCourse, int homeEcts, String hostCourse, Integer hostEcts,
                         String justification, boolean covered) {}

    record Comparison(Recommendation recommendation, List<ComparisonRow> rows, int uncovered) {}

    Results recommend(ProfileRequest profile);

    Comparison compare(ProfileRequest profile, Long agreementId);
}
