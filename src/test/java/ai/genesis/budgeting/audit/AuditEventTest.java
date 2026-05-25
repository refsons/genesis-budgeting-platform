package ai.genesis.budgeting.audit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link AuditEvent}.
 *
 * <p>GEN-84 — MAU Tracking
 */
@DisplayName("AuditEvent")
class AuditEventTest {

    @Test
    @DisplayName("constructor sets all fields and generates a UUID event ID")
    void constructorSetsFields() {
        final Instant now = Instant.parse("2025-06-01T10:00:00Z");
        final AuditEvent event = new AuditEvent("TEST_EVENT", "hash123", now, "some detail");

        assertThat(event.getEventId()).isNotBlank();
        assertThat(event.getEventType()).isEqualTo("TEST_EVENT");
        assertThat(event.getSubjectId()).isEqualTo("hash123");
        assertThat(event.getOccurredAt()).isEqualTo(now);
        assertThat(event.getDetail()).isEqualTo("some detail");
    }

    @Test
    @DisplayName("each instance gets a unique event ID")
    void uniqueEventIds() {
        final Instant now = Instant.now();
        final AuditEvent e1 = new AuditEvent("T", "h", now, null);
        final AuditEvent e2 = new AuditEvent("T", "h", now, null);
        assertThat(e1.getEventId()).isNotEqualTo(e2.getEventId());
    }

    @Test
    @DisplayName("null eventType throws NullPointerException")
    void nullEventTypeThrows() {
        assertThatThrownBy(() -> new AuditEvent(null, "hash", Instant.now(), "d"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("null subjectId throws NullPointerException")
    void nullSubjectIdThrows() {
        assertThatThrownBy(() -> new AuditEvent("T", null, Instant.now(), "d"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("null occurredAt throws NullPointerException")
    void nullOccurredAtThrows() {
        assertThatThrownBy(() -> new AuditEvent("T", "h", null, "d"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("null detail is permitted")
    void nullDetailPermitted() {
        final AuditEvent event = new AuditEvent("T", "h", Instant.now(), null);
        assertThat(event.getDetail()).isNull();
    }

    @Test
    @DisplayName("toString contains key fields")
    void toStringContainsFields() {
        final AuditEvent event = new AuditEvent("MY_TYPE", "myhash", Instant.now(), "info");
        assertThat(event.toString())
                .contains("MY_TYPE")
                .contains("myhash")
                .contains("info");
    }
}
