package ro.universitate.erasmus.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import ro.universitate.erasmus.entity.Course;
import ro.universitate.erasmus.entity.CourseEquivalence;
import ro.universitate.erasmus.entity.ExchangeAgreement;
import ro.universitate.erasmus.entity.StudyProgram;

@Service
public class EquivalenceValidationServiceImpl implements EquivalenceValidationService {

    @Override
    public void validateAgreementParties(StudyProgram home, StudyProgram host) {
        if (home == null || host == null || home.getFaculty() == null || host.getFaculty() == null
                || home.getFaculty().getUniversity() == null || host.getFaculty().getUniversity() == null) {
            throw new ApiConflictException("Programele parteneriatului trebuie să aparțină unor universități valide.");
        }
        if (Objects.equals(home.getFaculty().getUniversity().getId(), host.getFaculty().getUniversity().getId())) {
            throw new ApiConflictException("Universitatea gazdă trebuie să fie diferită de universitatea de origine.");
        }
    }

    @Override
    public void validateEquivalenceCompatibility(ExchangeAgreement agreement, Course home, Course host) {
        if (!Objects.equals(home.getProgram().getId(), agreement.getHomeProgram().getId())
                || !Objects.equals(host.getProgram().getId(), agreement.getHostProgram().getId())) {
            throw new ApiConflictException("Cursurile trebuie să aparțină programelor din parteneriat.");
        }
        if (!Objects.equals(home.getAcademicYear(), agreement.getAcademicYear())
                || !Objects.equals(host.getAcademicYear(), agreement.getAcademicYear())
                || home.getSemester() != agreement.getSemester()
                || host.getSemester() != agreement.getSemester()) {
            throw new ApiConflictException("Cursurile trebuie să aparțină perioadei din parteneriat.");
        }
        if (home.getEcts() != host.getEcts()) {
            throw new ApiConflictException("Cursurile echivalate trebuie să aibă același număr de ECTS.");
        }
    }

    @Override
    public Map<Long, CourseEquivalence> validateAndMatchEquivalences(ExchangeAgreement agreement,
                                                                     List<Course> curriculum,
                                                                     List<CourseEquivalence> pairs) {
        if (agreement.getHomeProgram() == null || agreement.getHostProgram() == null
                || agreement.getHomeProgram().getFaculty() == null || agreement.getHostProgram().getFaculty() == null
                || agreement.getHomeProgram().getFaculty().getUniversity() == null
                || agreement.getHostProgram().getFaculty().getUniversity() == null
                || Objects.equals(agreement.getHomeProgram().getFaculty().getUniversity().getId(),
                    agreement.getHostProgram().getFaculty().getUniversity().getId())) {
            throw new DataIntegrityException("Universitate gazdă invalidă");
        }
        Set<Long> curriculumIds = curriculum.stream().map(Course::getId).collect(Collectors.toSet());
        Set<Long> homeUsed = new HashSet<>();
        Set<Long> hostUsed = new HashSet<>();
        Map<Long, CourseEquivalence> matched = new HashMap<>();
        for (CourseEquivalence e : pairs) {
            Course home = e.getHomeCourse();
            Course host = e.getHostCourse();
            if (home == null || host == null
                    || home.getProgram() == null || host.getProgram() == null
                    || home.getId() == null || host.getId() == null
                    || e.getJustification() == null || e.getJustification().isBlank()
                    || !Objects.equals(home.getProgram().getId(), agreement.getHomeProgram().getId())
                    || !Objects.equals(host.getProgram().getId(), agreement.getHostProgram().getId())
                    || !Objects.equals(home.getAcademicYear(), agreement.getAcademicYear())
                    || !Objects.equals(host.getAcademicYear(), agreement.getAcademicYear())
                    || home.getSemester() != agreement.getSemester()
                    || host.getSemester() != agreement.getSemester()
                    || home.getEcts() != host.getEcts()
                    || !homeUsed.add(home.getId())
                    || !hostUsed.add(host.getId())) {
                throw new DataIntegrityException("Echivalare inconsistentă în parteneriatul " + agreement.getId());
            }
            if (curriculumIds.contains(home.getId())) {
                matched.put(home.getId(), e);
            }
        }
        return matched;
    }

    @Override
    public List<String> collectEquivalenceErrors(ExchangeAgreement agreement, List<CourseEquivalence> pairs) {
        List<String> errors = new ArrayList<>();
        Long homeProgramId = agreement.getHomeProgram() == null ? null : agreement.getHomeProgram().getId();
        Long hostProgramId = agreement.getHostProgram() == null ? null : agreement.getHostProgram().getId();
        Set<Long> homeIds = new HashSet<>();
        Set<Long> hostIds = new HashSet<>();
        for (CourseEquivalence e : pairs) {
            Course home = e.getHomeCourse();
            Course host = e.getHostCourse();
            if (home == null || host == null || home.getId() == null || host.getId() == null
                    || e.getJustification() == null || e.getJustification().isBlank()) {
                errors.add("Echivalare incompletă: " + e.getId());
                continue;
            }
            if (!homeIds.add(home.getId())) {
                errors.add("Curs de origine folosit de două ori: " + home.getId());
            }
            if (!hostIds.add(host.getId())) {
                errors.add("Curs gazdă folosit de două ori: " + host.getId());
            }
            Long equivalenceHomeProgramId = home.getProgram() == null ? null : home.getProgram().getId();
            Long equivalenceHostProgramId = host.getProgram() == null ? null : host.getProgram().getId();
            if (homeProgramId == null || !Objects.equals(equivalenceHomeProgramId, homeProgramId)) {
                errors.add("Program de origine greșit: " + e.getId());
            }
            if (hostProgramId == null || !Objects.equals(equivalenceHostProgramId, hostProgramId)) {
                errors.add("Program gazdă greșit: " + e.getId());
            }
            if (home.getAcademicYear() == null || home.getAcademicYear().isBlank()
                    || host.getAcademicYear() == null || host.getAcademicYear().isBlank()
                    || !Objects.equals(home.getAcademicYear(), agreement.getAcademicYear())
                    || !Objects.equals(host.getAcademicYear(), agreement.getAcademicYear())
                    || home.getSemester() != agreement.getSemester()
                    || host.getSemester() != agreement.getSemester()) {
                errors.add("Perioadă greșită: " + e.getId());
            }
            if (home.getEcts() != host.getEcts()) {
                errors.add("ECTS diferite: " + e.getId());
            }
        }
        return errors;
    }
}
