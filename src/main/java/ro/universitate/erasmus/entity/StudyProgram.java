package ro.universitate.erasmus.entity;

import jakarta.persistence.Column;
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

/**
 * Academic study program offered by a {@link Faculty}.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"faculty_id", "name"}))
public class StudyProgram {
    public enum Level { BACHELOR }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(nullable = false)
    private Faculty faculty;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Level level;

    protected StudyProgram() {}

    public StudyProgram(Faculty faculty, String name) {
        this.faculty = faculty;
        this.name = name;
        this.level = Level.BACHELOR;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public Faculty getFaculty() { return faculty; }

    public String getName() { return name; }

    public Level getLevel() { return level; }
}
