package ai.genesis.budgeting.statestore;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe, in-memory implementation of {@link StateStore}.
 *
 * <p>This implementation fulfils the ADR-007 state-store abstraction requirement for
 * the budgeting-platform. A production deployment would swap this for a Firestore-backed
 * implementation without changing any calling code.
 *
 * <p>GEN-84 — MAU Tracking
 */
@Component
public class InMemoryStateStore<K, V> implements StateStore<K, V> {

    private final Map<K, V> store = new ConcurrentHashMap<>();

    /** Constructor injection — no field wiring (INV-003). */
    public InMemoryStateStore() {
        // default no-arg constructor intentionally empty; Spring manages lifecycle
    }

    @Override
    public void put(final K key, final V value) {
        if (key == null) {
            throw new IllegalArgumentException("StateStore key must not be null");
        }
        if (value == null) {
            throw new IllegalArgumentException("StateStore value must not be null");
        }
        store.put(key, value);
    }

    @Override
    public Optional<V> get(final K key) {
        return Optional.ofNullable(store.get(key));
    }

    @Override
    public List<V> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(store.values()));
    }

    @Override
    public void remove(final K key) {
        store.remove(key);
    }
}
