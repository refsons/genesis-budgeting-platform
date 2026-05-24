package ai.genesis.budgeting.mau;

import ai.genesis.budgeting.audit.AuditEventPublisher;
import ai.genesis.budgeting.statestore.InMemoryStateStore;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;

/**
 * Unit tests for {@link MauMetricsExporter}.
 *
 * <p>GEN-84 — MAU Tracking
 */
@DisplayName("MauMetricsExporter")
class MauMetricsExporterTest {

    private static final Instant FIXED_NOW = Instant.parse("2025-06-15T12:00:00Z");

    @Test
    @DisplayName("registers gauge with correct metric name")
    void registersGaugeWithCorrectName() {
        final MeterRegistry registry  = new SimpleMeterRegistry();
        final MauTrackingService svc  = buildService();
        new MauMetricsExporter(svc, registry);

        final Gauge gauge = registry.find(MauMetricsExporter.METRIC_NAME).gauge();
        assertThat(gauge).isNotNull();
    }

    @Test
    @DisplayName("gauge reports 0 when no activity recorded")
    void gaugeReportsZeroInitially() {
        final MeterRegistry registry = new SimpleMeterRegistry();
        final MauTrackingService svc = buildService();
        new MauMetricsExporter(svc, registry);

        final Gauge gauge = registry.find(MauMetricsExporter.METRIC_NAME).gauge();
        assertThat(gauge).isNotNull();
        assertThat(gauge.value()).isZero();
    }

    @Test
    @DisplayName("gauge reflects actual MAU count after activity is recorded")
    void gaugeReflectsActualCount() {
        final MeterRegistry registry = new SimpleMeterRegistry();
        final MauTrackingService svc = buildService();
        new MauMetricsExporter(svc, registry);

        svc.recordActivity("user-X", MauEventType.ADD_TRANSACTION);
        svc.recordActivity("user-Y", MauEventType.VIEW_DASHBOARD);

        final Gauge gauge = registry.find(MauMetricsExporter.METRIC_NAME).gauge();
        assertThat(gauge).isNotNull();
        assertThat(gauge.value()).isEqualTo(2.0);
    }

    @Test
    @DisplayName("gauge has '30d' window tag")
    void gaugeHasWindowTag() {
        final MeterRegistry registry = new SimpleMeterRegistry();
        final MauTrackingService svc = buildService();
        new MauMetricsExporter(svc, registry);

        final Gauge gauge = registry.find(MauMetricsExporter.METRIC_NAME)
                .tag("window", "30d")
                .gauge();
        assertThat(gauge).isNotNull();
    }

    // -----------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------

    private MauTrackingService buildService() {
        final AuditEventPublisher publisher = mock(AuditEventPublisher.class);
        doNothing().when(publisher).publish(any());
        return new MauTrackingService(
                new InMemoryStateStore<>(),
                publisher,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );
    }
}
