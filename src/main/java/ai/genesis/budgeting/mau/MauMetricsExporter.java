package ai.genesis.budgeting.mau;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/**
 * Registers a Prometheus gauge that exposes the current MAU count on
 * {@code /actuator/prometheus} for ARGUS alerting.
 *
 * <p>Metric name: {@code budgeting_mau_active_users_total}<br>
 * Type: Gauge (re-evaluated on every scrape via the supplier lambda)<br>
 * Label: {@code window="30d"} — identifies the rolling-window definition
 *
 * <p>GEN-84 — MAU Tracking
 */
@Component
public class MauMetricsExporter {

    /** Prometheus metric name for the MAU gauge. */
    public static final String METRIC_NAME = "budgeting_mau_active_users_total";

    private final MauTrackingService mauTrackingService;

    /**
     * Constructor injection (INV-003).
     *
     * <p>The gauge is registered immediately on construction so it is visible to the
     * Prometheus scraper from the very first scrape after startup.
     *
     * @param mauTrackingService the service that owns the MAU count computation
     * @param meterRegistry      the Micrometer registry (auto-configured by Spring Boot Actuator)
     */
    public MauMetricsExporter(final MauTrackingService mauTrackingService,
                               final MeterRegistry meterRegistry) {
        this.mauTrackingService = mauTrackingService;
        registerGauge(meterRegistry);
    }

    private void registerGauge(final MeterRegistry meterRegistry) {
        Gauge.builder(METRIC_NAME, mauTrackingService, MauTrackingService::countActiveUsers)
                .description("Number of distinct active users in the rolling 30-day MAU window (GEN-84)")
                .tag("window", "30d")
                .register(meterRegistry);
    }
}
