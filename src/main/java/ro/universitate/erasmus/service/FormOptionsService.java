package ro.universitate.erasmus.service;

import java.util.List;
import ro.universitate.erasmus.dto.ProfileRequest;
import ro.universitate.erasmus.entity.Faculty;
import ro.universitate.erasmus.entity.Semester;
import ro.universitate.erasmus.entity.StudyProgram;
import ro.universitate.erasmus.entity.University;

/**
 * Service providing cascading form options for selecting a student profile.
 */
public interface FormOptionsService {
    record Options(List<University> universities, List<Faculty> faculties, List<StudyProgram> programs,
                          List<Integer> studyYears, List<String> academicYears, List<Semester> semesters,
                          Long universityId, Long facultyId, Long programId, Integer studyYear,
                          String academicYear, Semester semester) {}

    Options options(ProfileRequest input);
}
