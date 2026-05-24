package ai.genesis.budgeting.config;

import ai.genesis.budgeting.mau.MauActivityRecord;
import ai.genesis.budgeting.statestore.InMemoryStateStore;
import ai.genesis.budgeting.statestore.StateStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Central Spring configuration for the GENESIS budgeting-platform.
 *
 * <p>All beans declared here use constructor injection (INV-003). This class is the
 * single place where implementation-level wiring decisions are made (e.g. which
 * StateStore implementation backs which domain entity).
 *
 * <p>GEN-84 — MAU Tracking
 */
@Configuration
public class BudgetingPlatformConfig {

    /**
     * UTC system clock — injectable for deterministic testing.
     *
     * @return system clock in UTC
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * Typed {@link StateStore} for MAU activity records.
     *
     * <p>Uses the in-memory implementation for now; a future story can swap this for
     * a Firestore-backed store by returning a different implementation from this
     * factory method, without touching any calling code (ADR-007 / DES-002).
     *
     * @return MAU activity record state-store
     */
    @Bean
    public StateStore<String, MauActivityRecord> mauActivityStateStore() {
        return new InMemoryStateStore<>();
    }
}
