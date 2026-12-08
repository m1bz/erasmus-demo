package ro.universitate.erasmus.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ro.universitate.erasmus.entity.AcademicYear;
import ro.universitate.erasmus.entity.Course;
import ro.universitate.erasmus.entity.Semester;

public interface CourseRepository extends JpaRepository<Course, Long> {
    @Override
    @EntityGraph(attributePaths = {"program", "program.faculty", "program.faculty.university"})
    Optional<Course> findById(Long id);

    @Override
    @EntityGraph(attributePaths = {"program", "program.faculty", "program.faculty.university"})
    List<Course> findAll();

    boolean existsByProgramIdAndAcademicYearAndSemester(Long programId, AcademicYear academicYear, Semester semester);

    @EntityGraph(attributePaths = {"program", "program.faculty", "program.faculty.university"})
    List<Course> findByProgramIdAndStudyYearAndAcademicYearAndSemesterOrderByCode(
        Long programId, int studyYear, AcademicYear academicYear, Semester semester);

    @EntityGraph(attributePaths = {"program", "program.faculty", "program.faculty.university"})
    @Query("select c from Course c where (:programId is null or c.program.id = :programId) " +
           "and (:academicYear is null or c.academicYear = :academicYear) " +
           "and (:semester is null or c.semester = :semester) " +
           "and (:studyYear is null or c.studyYear = :studyYear) " +
           "order by c.program.faculty.university.name, c.program.faculty.name, c.program.name, c.code")
    List<Course> findCatalogCourses(@Param("programId") Long programId,
                                    @Param("academicYear") AcademicYear academicYear,
                                    @Param("semester") Semester semester,
                                    @Param("studyYear") Integer studyYear);
}
