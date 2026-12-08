package ro.universitate.erasmus.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ro.universitate.erasmus.entity.AcademicYear;
import ro.universitate.erasmus.entity.ExchangeAgreement;
import ro.universitate.erasmus.entity.Semester;

public interface ExchangeAgreementRepository extends JpaRepository<ExchangeAgreement, Long> {
    @Override
    @EntityGraph(attributePaths = {
        "homeProgram", "homeProgram.faculty", "homeProgram.faculty.university",
        "hostProgram", "hostProgram.faculty", "hostProgram.faculty.university"
    })
    Optional<ExchangeAgreement> findById(Long id);

    @Override
    @EntityGraph(attributePaths = {
        "homeProgram", "homeProgram.faculty", "homeProgram.faculty.university",
        "hostProgram", "hostProgram.faculty", "hostProgram.faculty.university"
    })
    List<ExchangeAgreement> findAll();

    @EntityGraph(attributePaths = {
        "homeProgram", "homeProgram.faculty", "homeProgram.faculty.university",
        "hostProgram", "hostProgram.faculty", "hostProgram.faculty.university"
    })
    List<ExchangeAgreement> findByHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(
        Long homeProgramId, AcademicYear academicYear, Semester semester);

    @EntityGraph(attributePaths = {
        "homeProgram", "homeProgram.faculty", "homeProgram.faculty.university",
        "hostProgram", "hostProgram.faculty", "hostProgram.faculty.university"
    })
    Optional<ExchangeAgreement> findByIdAndHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(
        Long id, Long homeProgramId, AcademicYear academicYear, Semester semester);

    boolean existsByHomeProgramIdAndHostProgramIdAndAcademicYearAndSemester(
        Long homeProgramId, Long hostProgramId, AcademicYear academicYear, Semester semester);

    @EntityGraph(attributePaths = {
        "homeProgram", "homeProgram.faculty", "homeProgram.faculty.university",
        "hostProgram", "hostProgram.faculty", "hostProgram.faculty.university"
    })
    @Query("select a from ExchangeAgreement a where (:homeProgramId is null or a.homeProgram.id = :homeProgramId) " +
           "and (:academicYear is null or a.academicYear = :academicYear) " +
           "and (:semester is null or a.semester = :semester) order by a.id")
    List<ExchangeAgreement> findCatalogAgreements(@Param("homeProgramId") Long homeProgramId,
                                                  @Param("academicYear") AcademicYear academicYear,
                                                  @Param("semester") Semester semester);
}
