package ro.universitate.erasmus.service;

import java.util.List;
import ro.universitate.erasmus.dto.api.AgreementDtos;
import ro.universitate.erasmus.dto.api.CatalogDtos;
import ro.universitate.erasmus.dto.api.EquivalenceDtos;
import ro.universitate.erasmus.entity.Semester;

/**
 * Query service for catalog entities and configured exchange agreements/equivalences.
 */
public interface CatalogReadService {
    List<CatalogDtos.UniversityResponse> universities();

    List<CatalogDtos.ProgramResponse> programs(Long universityId, Long facultyId);

    List<CatalogDtos.CourseResponse> courses(Long programId, String academicYear, Semester semester, Integer studyYear);

    List<AgreementDtos.AgreementResponse> agreements(Long homeProgramId, String academicYear, Semester semester);

    AgreementDtos.AgreementResponse agreement(Long id);

    List<EquivalenceDtos.EquivalenceResponse> equivalences(Long agreementId);

    EquivalenceDtos.EquivalenceResponse equivalence(Long id);
}
