package ro.universitate.erasmus.service;

import ro.universitate.erasmus.dto.api.AgreementDtos;
import ro.universitate.erasmus.dto.api.EquivalenceDtos;

/**
 * Command service managing exchange agreements and course equivalences.
 */
public interface CatalogWriteService {
    AgreementDtos.AgreementResponse createAgreement(AgreementDtos.CreateAgreementRequest request);

    AgreementDtos.AgreementResponse setAgreementActive(Long agreementId, boolean active);

    EquivalenceDtos.EquivalenceResponse createEquivalence(EquivalenceDtos.CreateEquivalenceRequest request);

    EquivalenceDtos.EquivalenceResponse updateEquivalence(Long equivalenceId, Long requestAgreementId,
                                                          Long homeCourseId, Long hostCourseId,
                                                          String justification);

    void deleteEquivalence(Long equivalenceId);
}
