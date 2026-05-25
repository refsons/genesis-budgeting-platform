package ai.genesis.budgeting.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * SLF4J-backed {@link AuditEventPublisher} implementation.
 *
 * <p>Logs every audit event at INFO level in a structured format that ARGUS log-shipping
 * can consume. A future story can replace this with a Pub/Sub or Firestore-backed
 * publisher without changing any upstream caller.
 *
 * <p>GEN-84 — MAU Tracking
 */
@Component
public class LoggingAuditEventPublisher implements AuditEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingAuditEventPublisher.class);

    /** Constructor injection — no field wiring (INV-003). */
    public LoggingAuditEventPublisher() {
        // managed by Spring
    }

    @Override
    public void publish(final AuditEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("AuditEvent must not be null");
        }
        log.info("AUDIT event_id={} event_type={} subject_id={} occurred_at={} detail={}",
                event.getEventId(),
                event.getEventType(),
                event.getSubjectId(),
                event.getOccurredAt(),
                event.getDetail());
    }
}
