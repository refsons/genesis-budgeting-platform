package ai.genesis.budgeting.audit;

/**
 * Abstraction for emitting {@link AuditEvent}s (INV-001).
 *
 * <p>Callers depend on this interface, not on any concrete transport. A production
 * implementation would write to the GENESIS audit ledger; the default implementation
 * logs to SLF4J so the service remains runnable without external dependencies.
 *
 * <p>GEN-84 — MAU Tracking
 */
public interface AuditEventPublisher {

    /**
     * Publish an audit event.
     *
     * @param event the event to publish (non-null)
     */
    void publish(AuditEvent event);
}
