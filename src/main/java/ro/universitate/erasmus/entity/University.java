package ro.universitate.erasmus.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Aggregate root representing a higher-education institution and its faculties.
 */
@Entity
@EntityListeners(EntityAuditListener.class)
public class University implements AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true)
    private String name;

    @NotBlank
    @Column(nullable = false)
    private String city;

    @NotBlank
    @Column(nullable = false)
    private String country;

    @OneToMany(mappedBy = "university", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Faculty> faculties = new ArrayList<>();

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected University() {}

    public University(String name, String city, String country) {
        this.name = name;
        this.city = city;
        this.country = country;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }

    public String getCity() { return city; }

    public String getCountry() { return country; }

    public List<Faculty> getFaculties() { return Collections.unmodifiableList(faculties); }

    public Instant getCreatedAt() { return createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }

    public void addFaculty(Faculty faculty) {
        if (faculty != null && !faculties.contains(faculty)) {
            faculties.add(faculty);
        }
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
