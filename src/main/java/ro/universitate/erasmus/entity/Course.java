package ro.universitate.erasmus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.Check;

/**
 * Curriculum course belonging to a {@link StudyProgram} for a specific study year and period.
 */
@Entity
@Check(constraints = "ects > 0")
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"program_id", "academic_year", "code"}))
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "program_id", nullable = false)
    private StudyProgram program;

    @NotBlank
    @Column(nullable = false)
    private String code;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @NotBlank
    @Size(max = 500)
    @Column(nullable = false, length = 500)
    private String description;

    @Positive
    @Column(nullable = false)
    private int ects;

    @Positive
    @Column(nullable = false)
    private int studyYear;

    @NotNull
    @Convert(converter = AcademicYearConverter.class)
    @Column(name = "academic_year", nullable = false)
    private AcademicYear academicYear;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Semester semester;

    protected Course() {}

    public Course(StudyProgram program, String code, String name, String description, int ects,
                  int studyYear, String academicYear, Semester semester) {
        this(program, code, name, description, ects, studyYear, AcademicYear.raw(academicYear), semester);
    }

    public Course(StudyProgram program, String code, String name, String description, int ects,
                  int studyYear, AcademicYear academicYear, Semester semester) {
        this.program = program;
        this.code = code;
        this.name = name;
        this.description = description;
        this.ects = ects;
        this.studyYear = studyYear;
        this.academicYear = academicYear;
        this.semester = semester;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public StudyProgram getProgram() { return program; }

    public String getCode() { return code; }

    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }

    public String getDescription() { return description; }

    public int getEcts() { return ects; }

    public void setEcts(int ects) { this.ects = ects; }

    public int getStudyYear() { return studyYear; }

    public void setStudyYear(int studyYear) { this.studyYear = studyYear; }

    public AcademicYear getAcademicYear() { return academicYear; }

    public String getAcademicYearValue() { return academicYear == null ? null : academicYear.value(); }

    public void setAcademicYear(AcademicYear academicYear) { this.academicYear = academicYear; }

    public void setAcademicYearValue(String academicYear) { this.academicYear = AcademicYear.raw(academicYear); }

    public Semester getSemester() { return semester; }

    public void setSemester(Semester semester) { this.semester = semester; }
}
