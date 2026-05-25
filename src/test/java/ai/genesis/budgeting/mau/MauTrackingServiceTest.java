package ai.genesis.budgeting.mau;

import ai.genesis.budgeting.audit.AuditEvent;
import ai.genesis.budgeting.audit.AuditEventPublisher;
import ai.genesis.budgeting.statestore.InMemoryStateStore;
import ai.genesis.budgeting.statestore.StateStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * Unit tests for {@link MauTrackingService}.
 *
 * <p>GEN-84 — MAU Tracking
 */
@DisplayName("MauTrackingService")
class MauTrackingServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2025-06-15T12:00:00Z");

    private StateStore<String, MauActivityRecord> stateStore;
    private AuditEventPublisher auditPublisher;
    private Clock fixedClock;
    private MauTrackingService service;

    @BeforeEach
    void setUp() {
        stateStore     = new InMemoryStateStore<>();
        auditPublisher = mock(AuditEventPublisher.class);
        fixedClock     = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        service        = new MauTrackingService(stateStore, auditPublisher, fixedClock);
    }

    // -----------------------------------------------------------------
    // recordActivity — happy paths
    // -----------------------------------------------------------------

    @Test
    @DisplayName("recordActivity persists a pseudonymised activity record")
    void recordActivityPersistsRecord() {
        final MauActivityRecord record = service.recordActivity("user-001", MauEventType.ADD_TRANSACTION);

        assertThat(record.recordId()).isNotBlank();
        assertThat(record.userIdHash()).isNotBlank().doesNotContain("user-001");
        assertThat(record.eventType()).isEqualTo(MauEventType.ADD_TRANSACTION);
        assertThat(record.recordedAt()).isEqualTo(FIXED_NOW);
    }

    @Test
    @DisplayName("recordActivity stores the record in the state-store")
    void recordActivityStoresInStateStore() {
        service.recordActivity("user-001", MauEventType.VIEW_DASHBOARD);
        final List<MauActivityRecord> all = stateStore.getAll();
        assertThat(all).hasSize(1);
        assertThat(all.get(0).eventType()).isEqualTo(MauEventType.VIEW_DASHBOARD);
    }

    @Test
    @DisplayName("recordActivity emits an AuditEvent (INV-001)")
    void recordActivityEmitsAuditEvent() {
        service.recordActivity("user-001", MauEventType.UPDATE_CATEGORY);

        final ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditPublisher, times(1)).publish(captor.capture());

        final AuditEvent emitted = captor.getValue();
        assertThat(emitted.getEventType()).isEqualTo("MAU_ACTIVITY_RECORDED");
        assertThat(emitted.getSubjectId()).doesNotContain("user-001"); // hash, not PII
        assertThat(emitted.getOccurredAt()).isEqualTo(FIXED_NOW);
        assertThat(emitted.getDetail()).contains("UPDATE_CATEGORY");
    }

    @Test
    @DisplayName("the same userId always produces the same hash (deterministic)")
    void deterministicHash() {
        final MauActivityRecord r1 = service.recordActivity("same-user", MauEventType.ADD_TRANSACTION);
        final MauActivityRecord r2 = service.recordActivity("same-user", MauEventType.VIEW_DASHBOARD);
        assertThat(r1.userIdHash()).isEqualTo(r2.userIdHash());
    }

    @Test
    @DisplayName("different userIds produce different hashes")
    void differentUserIdsDifferentHashes() {
        final MauActivityRecord r1 = service.recordActivity("user-A", MauEventType.ADD_TRANSACTION);
        final MauActivityRecord r2 = service.recordActivity("user-B", MauEventType.ADD_TRANSACTION);
        assertThat(r1.userIdHash()).isNotEqualTo(r2.userIdHash());
    }

    @Test
    @DisplayName("all three qualifying event types are accepted")
    void allEventTypesAccepted() {
        service.recordActivity("u1", MauEventType.ADD_TRANSACTION);
        service.recordActivity("u2", MauEventType.VIEW_DASHBOARD);
        service.recordActivity("u3", MauEventType.UPDATE_CATEGORY);
        assertThat(stateStore.getAll()).hasSize(3);
    }

    // -----------------------------------------------------------------
    // recordActivity — validation
    // -----------------------------------------------------------------

    @Test
    @DisplayName("null userId throws IllegalArgumentException")
    void nullUserIdThrows() {
        assertThatThrownBy(() -> service.recordActivity(null, MauEventType.ADD_TRANSACTION))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("userId");
    }

    @Test
    @DisplayName("blank userId throws IllegalArgumentException")
    void blankUserIdThrows() {
        assertThatThrownBy(() -> service.recordActivity("  ", MauEventType.ADD_TRANSACTION))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("userId");
    }

    @Test
    @DisplayName("null eventType throws IllegalArgumentException")
    void nullEventTypeThrows() {
        assertThatThrownBy(() -> service.recordActivity("user-1", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventType");
    }

    // -----------------------------------------------------------------
    // countActiveUsers
    // -----------------------------------------------------------------

    @Test
    @DisplayName("countActiveUsers returns 0 when store is empty")
    void countEmptyStore() {
        assertThat(service.countActiveUsers()).isZero();
    }

    @Test
    @DisplayName("countActiveUsers counts distinct active users in 30-day window")
    void countDistinctUsers() {
        // Two records for same user, one for another
        service.recordActivity("user-A", MauEventType.ADD_TRANSACTION);
        service.recordActivity("user-A", MauEventType.VIEW_DASHBOARD);
        service.recordActivity("user-B", MauEventType.UPDATE_CATEGORY);

        assertThat(service.countActiveUsers()).isEqualTo(2);
    }

    @Test
    @DisplayName("countActiveUsers excludes records outside the 30-day window")
    void countExcludesOldRecords() {
        // Put a record older than 30 days directly into the store
        final Instant old = FIXED_NOW.minus(MauTrackingService.ACTIVE_WINDOW).minusSeconds(1);
        stateStore.put("old-record", new MauActivityRecord("old-record", "oldhash", MauEventType.ADD_TRANSACTION, old));

        // And one fresh record
        service.recordActivity("fresh-user", MauEventType.VIEW_DASHBOARD);

        assertThat(service.countActiveUsers()).isEqualTo(1);
    }

    @Test
    @DisplayName("countActiveUsers counts user only once even with many events")
    void countDeduplicatesUser() {
        for (int i = 0; i < 10; i++) {
            service.recordActivity("repeated-user", MauEventType.ADD_TRANSACTION);
        }
        assertThat(service.countActiveUsers()).isEqualTo(1);
    }

    // -----------------------------------------------------------------
    // evictExpiredRecords
    // -----------------------------------------------------------------

    @Test
    @DisplayName("evictExpiredRecords removes records older than 35 days")
    void evictExpiredRecords() {
        final Instant expired = FIXED_NOW.minus(MauTrackingService.EXPIRY_DAYS).minusSeconds(1);
        stateStore.put("exp-1", new MauActivityRecord("exp-1", "hash1", MauEventType.ADD_TRANSACTION, expired));
        stateStore.put("exp-2", new MauActivityRecord("exp-2", "hash2", MauEventType.VIEW_DASHBOARD, expired));

        // Add a non-expired record
        service.recordActivity("current-user", MauEventType.ADD_TRANSACTION);

        // After recordActivity, eviction runs inline — expired records should be gone
        final List<MauActivityRecord> remaining = stateStore.getAll();
        assertThat(remaining).hasSize(1);
        assertThat(remaining.get(0).userIdHash()).doesNotContain("hash1").doesNotContain("hash2");
    }

    @Test
    @DisplayName("evictExpiredRecords keeps records within 35 days")
    void evictKeepsFreshRecords() {
        final Instant fresh = FIXED_NOW.minus(MauTrackingService.EXPIRY_DAYS).plusSeconds(1);
        stateStore.put("fresh-rec", new MauActivityRecord("fresh-rec", "freshhash", MauEventType.VIEW_DASHBOARD, fresh));

        service.evictExpiredRecords();

        assertThat(stateStore.getAll()).hasSize(1);
    }

    // -----------------------------------------------------------------
    // hashUserId
    // -----------------------------------------------------------------

    @Test
    @DisplayName("hashUserId returns 64-char hex string")
    void hashUserIdFormat() {
        final String hash = service.hashUserId("some-user");
        assertThat(hash).hasSize(64).matches("[0-9a-f]+");
    }
}
