package ro.universitate.erasmus.entity;

import java.time.Instant;

/**
 * Contract for JPA entities tracked by {@link EntityAuditListener}.
 */
public interface AuditableEntity {
    void markCreated(Instant timestamp);

    void markUpdated(Instant timestamp);
}
