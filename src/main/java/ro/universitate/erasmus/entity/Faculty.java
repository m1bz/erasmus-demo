package ro.universitate.erasmus.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Faculty belonging to a {@link University} aggregate.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"university_id", "name"}))
public class Faculty {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(nullable = false)
    private University university;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @OneToMany(mappedBy = "faculty", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StudyProgram> programs = new ArrayList<>();

    protected Faculty() {}

    public Faculty(University university, String name) {
        this.university = university;
        this.name = name;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public University getUniversity() { return university; }

    public String getName() { return name; }

    public List<StudyProgram> getPrograms() { return Collections.unmodifiableList(programs); }

    public void addProgram(StudyProgram program) {
        if (program != null && !programs.contains(program)) {
            programs.add(program);
        }
    }
}
