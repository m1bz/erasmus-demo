package ro.universitate.erasmus.entity;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreRemove;
import jakarta.persistence.PreUpdate;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * JPA entity listener maintaining audit timestamps and emitting lifecycle logs.
 */
public class EntityAuditListener {
    private static final Logger log = LoggerFactory.getLogger(EntityAuditListener.class);

    @PrePersist
    public void onPrePersist(Object target) {
        if (target instanceof AuditableEntity auditable) {
            Instant now = Instant.now();
            auditable.markCreated(now);
        }
        log.debug("Persisting entity {}", target.getClass().getSimpleName());
    }

    @PreUpdate
    public void onPreUpdate(Object target) {
        if (target instanceof AuditableEntity auditable) {
            auditable.markUpdated(Instant.now());
        }
        log.debug("Updating entity {}", target.getClass().getSimpleName());
    }

    @PreRemove
    public void onPreRemove(Object target) {
        log.debug("Removing entity {}", target.getClass().getSimpleName());
    }
}
