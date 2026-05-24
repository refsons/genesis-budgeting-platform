package ai.genesis.budgeting.statestore;

import java.util.List;
import java.util.Optional;

/**
 * Shared state-store abstraction (ADR-007).
 *
 * <p>All persistence in the budgeting-platform MUST route through this interface.
 * Direct database-client wiring is prohibited (DES-002). Cross-cutting concerns
 * (audit, retry, transaction boundaries) are handled by implementations of this
 * interface, not in calling code.
 *
 * <p>GEN-84 — MAU Tracking
 */
public interface StateStore<K, V> {

    /**
     * Persist or overwrite a value under the given key.
     *
     * @param key   the storage key (non-null)
     * @param value the value to store (non-null)
     */
    void put(K key, V value);

    /**
     * Retrieve a value by its key.
     *
     * @param key the storage key
     * @return an {@link Optional} containing the value, or empty if absent
     */
    Optional<V> get(K key);

    /**
     * Return all stored values as an unmodifiable list.
     *
     * @return all values currently in the store
     */
    List<V> getAll();

    /**
     * Remove a value by its key.
     *
     * @param key the storage key to remove
     */
    void remove(K key);
}
