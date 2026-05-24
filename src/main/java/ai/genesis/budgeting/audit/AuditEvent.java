package ai.genesis.budgeting.audit;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable domain event emitted for every state-changing operation (INV-001).
 *
 * <p>No PII is stored here — the {@code subjectId} field contains only a
 * pseudonymised userId hash (SHA-256 hex), never a raw user identifier.
 *
 * <p>GEN-84 — MAU Tracking
 */
public final class AuditEvent {

    private final String eventId;
    private final String eventType;
    private final String subjectId;   // pseudonymised userId hash — no PII
    private final Instant occurredAt;
    private final String detail;

    /**
     * Construct an audit event with an auto-generated UUID event ID.
     *
     * @param eventType   the type of operation that occurred (non-null)
     * @param subjectId   pseudonymised subject identifier, e.g. SHA-256 hash (non-null)
     * @param occurredAt  when the event occurred (non-null)
     * @param detail      optional human-readable detail; may be null
     */
    public AuditEvent(final String eventType,
                      final String subjectId,
                      final Instant occurredAt,
                      final String detail) {
        this.eventId = UUID.randomUUID().toString();
        this.eventType = Objects.requireNonNull(eventType, "eventType must not be null");
        this.subjectId = Objects.requireNonNull(subjectId, "subjectId must not be null");
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        this.detail = detail;
    }

    public String getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getSubjectId() {
        return subjectId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getDetail() {
        return detail;
    }

    @Override
    public String toString() {
        return "AuditEvent{"
                + "eventId='" + eventId + '\''
                + ", eventType='" + eventType + '\''
                + ", subjectId='" + subjectId + '\''
                + ", occurredAt=" + occurredAt
                + ", detail='" + detail + '\''
                + '}';
    }
}
