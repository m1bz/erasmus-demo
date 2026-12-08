package ro.universitate.erasmus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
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
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Component entity inside an {@link ExchangeAgreement} aggregate representing a 1:1 course equivalence.
 */
@Entity
@EntityListeners(EntityAuditListener.class)
@Table(uniqueConstraints = {
    @UniqueConstraint(columnNames = {"agreement_id", "home_course_id"}),
    @UniqueConstraint(columnNames = {"agreement_id", "host_course_id"})
})
public class CourseEquivalence implements AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "agreement_id", nullable = false)
    private ExchangeAgreement agreement;

    @NotNull
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "home_course_id", nullable = false)
    private Course homeCourse;

    @NotNull
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "host_course_id", nullable = false)
    private Course hostCourse;

    @NotBlank
    @Size(max = 700)
    @Column(nullable = false, length = 700)
    private String justification;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected CourseEquivalence() {}

    public CourseEquivalence(ExchangeAgreement agreement, Course homeCourse, Course hostCourse, String justification) {
        this.agreement = agreement;
        this.homeCourse = homeCourse;
        this.hostCourse = hostCourse;
        this.justification = justification;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public ExchangeAgreement getAgreement() { return agreement; }

    public Course getHomeCourse() { return homeCourse; }

    public Course getHostCourse() { return hostCourse; }

    public String getJustification() { return justification; }

    public Instant getCreatedAt() { return createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }

    public void reassign(Course homeCourse, Course hostCourse, String justification) {
        this.homeCourse = homeCourse;
        this.hostCourse = hostCourse;
        this.justification = justification;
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
