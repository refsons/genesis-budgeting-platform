package ai.genesis.budgeting.mau;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link MauActivityRecord}.
 *
 * <p>GEN-84 — MAU Tracking
 */
@DisplayName("MauActivityRecord")
class MauActivityRecordTest {

    private static final Instant BASE = Instant.parse("2025-06-01T12:00:00Z");

    @Test
    @DisplayName("valid record is constructed successfully")
    void validRecord() {
        final MauActivityRecord r = new MauActivityRecord("id-1", "hash1", MauEventType.ADD_TRANSACTION, BASE);
        assertThat(r.recordId()).isEqualTo("id-1");
        assertThat(r.userIdHash()).isEqualTo("hash1");
        assertThat(r.eventType()).isEqualTo(MauEventType.ADD_TRANSACTION);
        assertThat(r.recordedAt()).isEqualTo(BASE);
    }

    @Test
    @DisplayName("null recordId throws NullPointerException")
    void nullRecordId() {
        assertThatThrownBy(() -> new MauActivityRecord(null, "h", MauEventType.VIEW_DASHBOARD, BASE))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("null userIdHash throws NullPointerException")
    void nullUserIdHash() {
        assertThatThrownBy(() -> new MauActivityRecord("id", null, MauEventType.VIEW_DASHBOARD, BASE))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("blank userIdHash throws IllegalArgumentException")
    void blankUserIdHash() {
        assertThatThrownBy(() -> new MauActivityRecord("id", "   ", MauEventType.VIEW_DASHBOARD, BASE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("null eventType throws NullPointerException")
    void nullEventType() {
        assertThatThrownBy(() -> new MauActivityRecord("id", "h", null, BASE))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("null recordedAt throws NullPointerException")
    void nullRecordedAt() {
        assertThatThrownBy(() -> new MauActivityRecord("id", "h", MauEventType.UPDATE_CATEGORY, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("isWithinWindow returns true when record is after windowStart")
    void isWithinWindowTrue() {
        final Instant windowStart = BASE.minusSeconds(3600);
        final MauActivityRecord r = new MauActivityRecord("id", "h", MauEventType.ADD_TRANSACTION, BASE);
        assertThat(r.isWithinWindow(windowStart)).isTrue();
    }

    @Test
    @DisplayName("isWithinWindow returns false when record is before windowStart")
    void isWithinWindowFalse() {
        final Instant windowStart = BASE.plusSeconds(3600);
        final MauActivityRecord r = new MauActivityRecord("id", "h", MauEventType.ADD_TRANSACTION, BASE);
        assertThat(r.isWithinWindow(windowStart)).isFalse();
    }

    @Test
    @DisplayName("isExpired returns true when record is before expiry threshold")
    void isExpiredTrue() {
        final Instant expiryThreshold = BASE.plusSeconds(1);
        final MauActivityRecord r = new MauActivityRecord("id", "h", MauEventType.UPDATE_CATEGORY, BASE);
        assertThat(r.isExpired(expiryThreshold)).isTrue();
    }

    @Test
    @DisplayName("isExpired returns false when record is after expiry threshold")
    void isExpiredFalse() {
        final Instant expiryThreshold = BASE.minusSeconds(1);
        final MauActivityRecord r = new MauActivityRecord("id", "h", MauEventType.UPDATE_CATEGORY, BASE);
        assertThat(r.isExpired(expiryThreshold)).isFalse();
    }
}
