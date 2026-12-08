package ro.universitate.erasmus.service;

import java.time.Instant;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AuditServiceImpl implements AuditService {
    private static final int MAX_RECENT_ENTRIES = 200;
    private static final Logger log = LoggerFactory.getLogger(AuditServiceImpl.class);
    private final Deque<AuditEntry> entries = new ConcurrentLinkedDeque<>();

    @Override
    public void record(String action, String entityType, Long entityId, String details) {
        AuditEntry entry = new AuditEntry(Instant.now(), action, entityType, entityId, details);
        entries.addFirst(entry);
        while (entries.size() > MAX_RECENT_ENTRIES) {
            entries.pollLast();
        }
        log.info("AUDIT action={} entityType={} entityId={} details={}", action, entityType, entityId, details);
    }

    @Override
    public List<AuditEntry> recentEntries() {
        return List.copyOf(entries);
    }
}
