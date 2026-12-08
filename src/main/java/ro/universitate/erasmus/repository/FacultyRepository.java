package ro.universitate.erasmus.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ro.universitate.erasmus.entity.Faculty;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {
    @Override
    @EntityGraph(attributePaths = "university")
    Optional<Faculty> findById(Long id);

    @EntityGraph(attributePaths = "university")
    List<Faculty> findByUniversityIdOrderByName(Long universityId);
}
