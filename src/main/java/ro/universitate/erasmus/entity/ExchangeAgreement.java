package ro.universitate.erasmus.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Aggregate root representing a bilateral Erasmus exchange agreement and its course equivalences.
 */
@Entity
@EntityListeners(EntityAuditListener.class)
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"home_program_id", "host_program_id", "academic_year", "semester"}))
public class ExchangeAgreement implements AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "home_program_id", nullable = false)
    private StudyProgram homeProgram;

    @NotNull
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "host_program_id", nullable = false)
    private StudyProgram hostProgram;

    @NotNull
    @Convert(converter = AcademicYearConverter.class)
    @Column(name = "academic_year", nullable = false)
    private AcademicYear academicYear;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Semester semester;

    @Column(nullable = false)
    private boolean active;

    @OneToMany(mappedBy = "agreement", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CourseEquivalence> equivalences = new ArrayList<>();

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected ExchangeAgreement() {}

    public ExchangeAgreement(StudyProgram homeProgram, StudyProgram hostProgram, String academicYear,
                             Semester semester, boolean active) {
        this(homeProgram, hostProgram, AcademicYear.raw(academicYear), semester, active);
    }

    public ExchangeAgreement(StudyProgram homeProgram, StudyProgram hostProgram, AcademicYear academicYear,
                             Semester semester, boolean active) {
        this.homeProgram = homeProgram;
        this.hostProgram = hostProgram;
        this.academicYear = academicYear;
        this.semester = semester;
        this.active = active;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public StudyProgram getHomeProgram() { return homeProgram; }

    public StudyProgram getHostProgram() { return hostProgram; }

    public AcademicYear getAcademicYear() { return academicYear; }

    public String getAcademicYearValue() { return academicYear == null ? null : academicYear.value(); }

    public Semester getSemester() { return semester; }

    public boolean isActive() { return active; }

    public List<CourseEquivalence> getEquivalences() { return Collections.unmodifiableList(equivalences); }

    public Instant getCreatedAt() { return createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    public void addEquivalence(CourseEquivalence equivalence) {
        if (equivalence != null && !equivalences.contains(equivalence)) {
            equivalences.add(equivalence);
        }
    }

    public void removeEquivalence(CourseEquivalence equivalence) {
        equivalences.remove(equivalence);
    }

    @Override
    public void markCreated(Instant timestamp) {
        this.createdAt = timestamp;
        this.updatedAt = timestamp;
    }

    @Override
    public void markUpdated(Instant timestamp) {
        this.updatedAt = timestamp;
    }
}
