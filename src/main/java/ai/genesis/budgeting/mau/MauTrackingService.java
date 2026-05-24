package ai.genesis.budgeting.mau;

import ai.genesis.budgeting.audit.AuditEvent;
import ai.genesis.budgeting.audit.AuditEventPublisher;
import ai.genesis.budgeting.statestore.StateStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Core service for Monthly Active User (MAU) tracking.
 *
 * <p><strong>Active-user definition (GEN-84):</strong> a user who performs at least one
 * budget-related action — {@code ADD_TRANSACTION}, {@code VIEW_DASHBOARD}, or
 * {@code UPDATE_CATEGORY} — within a rolling 30-day window.
 *
 * <p><strong>Privacy:</strong> only the SHA-256 hex hash of the raw userId is stored.
 * No PII enters the state-store.
 *
 * <p><strong>Retention:</strong> records expire after 35 days ({@link #EXPIRY_DAYS}).
 * The {@link #evictExpiredRecords()} method purges stale entries; it should be
 * triggered periodically (e.g. via a scheduled task or on each write).
 *
 * <p><strong>Invariants:</strong>
 * <ul>
 *   <li>INV-001 — every activity record write emits an {@link AuditEvent}.</li>
 *   <li>INV-003 — constructor injection only; no {@code @Autowired} field injection.</li>
 * </ul>
 *
 * <p>GEN-84 — MAU Tracking
 */
@Service
public class MauTrackingService {

    private static final Logger log = LoggerFactory.getLogger(MauTrackingService.class);

    /** Rolling window for the active-user definition. */
    static final Duration ACTIVE_WINDOW = Duration.ofDays(30);

    /** GDPR hard-expiry: records older than this are purged. */
    static final Duration EXPIRY_DAYS = Duration.ofDays(35);

    private static final String HASH_ALGORITHM = "SHA-256";

    private final StateStore<String, MauActivityRecord> stateStore;
    private final AuditEventPublisher auditEventPublisher;
    private final Clock clock;

    /**
     * Constructor injection (INV-003).
     *
     * @param stateStore           the shared state-store abstraction (ADR-007)
     * @param auditEventPublisher  publisher for INV-001 audit events
     * @param clock                clock used for timestamps (injectable for testing)
     */
    public MauTrackingService(final StateStore<String, MauActivityRecord> stateStore,
                              final AuditEventPublisher auditEventPublisher,
                              final Clock clock) {
        this.stateStore = stateStore;
        this.auditEventPublisher = auditEventPublisher;
        this.clock = clock;
    }

    /**
     * Record a qualifying budget activity for a given user.
     *
     * <p>The raw {@code userId} is hashed with SHA-256 before storage — no PII persisted.
     * An {@link AuditEvent} is emitted for every successful write (INV-001).
     * Expired records are evicted inline to keep the store bounded.
     *
     * @param userId    the raw user identifier (hashed before storage; not persisted)
     * @param eventType the qualifying budget action
     * @return the persisted {@link MauActivityRecord} (with pseudonymised hash)
     * @throws IllegalArgumentException if userId is null/blank or eventType is null
     */
    public MauActivityRecord recordActivity(final String userId, final MauEventType eventType) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("userId must not be null or blank");
        }
        if (eventType == null) {
            throw new IllegalArgumentException("eventType must not be null");
        }

        final String userIdHash = hashUserId(userId);
        final String recordId   = UUID.randomUUID().toString();
        final Instant now       = clock.instant();

        final MauActivityRecord record = new MauActivityRecord(recordId, userIdHash, eventType, now);
        stateStore.put(recordId, record);

        log.debug("MAU activity recorded: recordId={} userIdHash={} eventType={}", recordId, userIdHash, eventType);

        // INV-001 — emit audit event for every state-changing write
        auditEventPublisher.publish(new AuditEvent(
                "MAU_ACTIVITY_RECORDED",
                userIdHash,
                now,
                "eventType=" + eventType.name()
        ));

        // Inline eviction keeps store bounded without a separate scheduler
        evictExpiredRecords();

        return record;
    }

    /**
     * Count distinct active users (by userIdHash) within the rolling 30-day window.
     *
     * <p>This is the MAU metric value exposed as a Prometheus gauge.
     *
     * @return count of distinct pseudonymised user hashes with at least one activity
     *         in the last 30 days
     */
    public long countActiveUsers() {
        final Instant windowStart = clock.instant().minus(ACTIVE_WINDOW);
        return stateStore.getAll()
                .stream()
                .filter(r -> r.isWithinWindow(windowStart))
                .map(MauActivityRecord::userIdHash)
                .collect(Collectors.toUnmodifiableSet())
                .size();
    }

    /**
     * Purge all activity records whose {@code recordedAt} timestamp predates the
     * 35-day GDPR retention threshold.
     *
     * <p>Called inline from {@link #recordActivity} and can also be triggered by a
     * scheduled job.
     */
    public void evictExpiredRecords() {
        final Instant expiryThreshold = clock.instant().minus(EXPIRY_DAYS);
        final List<MauActivityRecord> expired = stateStore.getAll()
                .stream()
                .filter(r -> r.isExpired(expiryThreshold))
                .toList();

        if (!expired.isEmpty()) {
            log.info("Evicting {} expired MAU activity record(s) (GDPR 35-day retention)", expired.size());
            expired.forEach(r -> stateStore.remove(r.recordId()));
        }
    }

    // -----------------------------------------------------------------
    // Internal helpers
    // -----------------------------------------------------------------

    /**
     * Compute a SHA-256 hex digest of the raw userId.
     *
     * @param userId raw user identifier
     * @return 64-character lowercase hex string — no PII
     */
    String hashUserId(final String userId) {
        try {
            final MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            final byte[] hashBytes = digest.digest(userId.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is mandated by the JVM spec — this path is unreachable in practice
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
