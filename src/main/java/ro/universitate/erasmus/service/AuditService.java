package ro.universitate.erasmus.service;

import java.time.Instant;
import java.util.List;

/**
 * Business audit service recording domain workflow state changes.
 */
public interface AuditService {
    record AuditEntry(Instant timestamp, String action, String entityType, Long entityId, String details) {}

    void record(String action, String entityType, Long entityId, String details);

    List<AuditEntry> recentEntries();
}
