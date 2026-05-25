package ai.genesis.budgeting.mau;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable, GDPR-compliant activity record stored in the state-store for MAU computation.
 *
 * <p><strong>Privacy contract:</strong> no PII is stored. The {@code userIdHash} field
 * holds a SHA-256 hex digest of the raw userId, making the record pseudonymous. The
 * raw userId is never persisted here.
 *
 * <p><strong>Retention policy:</strong> records MUST be considered expired after 35 days
 * from {@code recordedAt} (GDPR data-minimisation; 5-day grace window beyond the 30-day
 * rolling window). The MAU count query filters to the 30-day window; the 35-day hard
 * expiry allows for eventual-consistency cleanup without losing in-window data.
 *
 * <p>GEN-84 — MAU Tracking
 *
 * @param recordId    unique identifier for this activity record (UUID)
 * @param userIdHash  SHA-256 hex digest of the raw userId — no PII
 * @param eventType   the qualifying budget action
 * @param recordedAt  wall-clock instant when the action occurred (UTC)
 */
public record MauActivityRecord(
        String recordId,
        String userIdHash,
        MauEventType eventType,
        Instant recordedAt
) {
    /**
     * Compact canonical constructor — validates all fields.
     */
    public MauActivityRecord {
        Objects.requireNonNull(recordId,   "recordId must not be null");
        Objects.requireNonNull(userIdHash, "userIdHash must not be null");
        Objects.requireNonNull(eventType,  "eventType must not be null");
        Objects.requireNonNull(recordedAt, "recordedAt must not be null");
        if (userIdHash.isBlank()) {
            throw new IllegalArgumentException("userIdHash must not be blank");
        }
    }

    /**
     * Returns {@code true} if this record falls within the supplied retention window
     * end-point, i.e. {@code recordedAt} is after {@code windowStart}.
     *
     * @param windowStart the earliest instant considered within window
     * @return true when this record is inside the active window
     */
    public boolean isWithinWindow(final Instant windowStart) {
        return recordedAt.isAfter(windowStart);
    }

    /**
     * Returns {@code true} if this record has passed the 35-day hard-expiry threshold.
     *
     * @param expiryThreshold instant marking 35 days in the past
     * @return true when this record is expired and eligible for deletion
     */
    public boolean isExpired(final Instant expiryThreshold) {
        return recordedAt.isBefore(expiryThreshold);
    }
}
