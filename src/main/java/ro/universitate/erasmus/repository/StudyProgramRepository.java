package ro.universitate.erasmus.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ro.universitate.erasmus.entity.StudyProgram;

public interface StudyProgramRepository extends JpaRepository<StudyProgram, Long> {
    @Override
    @EntityGraph(attributePaths = {"faculty", "faculty.university"})
    Optional<StudyProgram> findById(Long id);

    @EntityGraph(attributePaths = {"faculty", "faculty.university"})
    List<StudyProgram> findByFacultyIdOrderByName(Long facultyId);

    @EntityGraph(attributePaths = {"faculty", "faculty.university"})
    @Query("select p from StudyProgram p where (:universityId is null or p.faculty.university.id = :universityId) " +
           "and (:facultyId is null or p.faculty.id = :facultyId) " +
           "order by p.faculty.university.name, p.faculty.name, p.name")
    List<StudyProgram> findCatalogPrograms(@Param("universityId") Long universityId,
                                           @Param("facultyId") Long facultyId);
}
