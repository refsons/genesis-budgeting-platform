package ai.genesis.budgeting.statestore;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link InMemoryStateStore}.
 *
 * <p>GEN-84 — MAU Tracking
 */
@DisplayName("InMemoryStateStore")
class InMemoryStateStoreTest {

    private InMemoryStateStore<String, String> store;

    @BeforeEach
    void setUp() {
        store = new InMemoryStateStore<>();
    }

    @Test
    @DisplayName("put and get a value by key")
    void putAndGet() {
        store.put("k1", "value1");
        final Optional<String> result = store.get("k1");
        assertThat(result).isPresent().contains("value1");
    }

    @Test
    @DisplayName("get returns empty Optional for absent key")
    void getAbsentKey() {
        assertThat(store.get("missing")).isEmpty();
    }

    @Test
    @DisplayName("getAll returns all stored values")
    void getAll() {
        store.put("a", "alpha");
        store.put("b", "beta");
        final List<String> all = store.getAll();
        assertThat(all).hasSize(2).containsExactlyInAnyOrder("alpha", "beta");
    }

    @Test
    @DisplayName("getAll returns unmodifiable list")
    void getAllIsUnmodifiable() {
        store.put("x", "val");
        assertThatThrownBy(() -> store.getAll().add("extra"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("remove deletes the entry")
    void remove() {
        store.put("del", "toDelete");
        store.remove("del");
        assertThat(store.get("del")).isEmpty();
        assertThat(store.getAll()).isEmpty();
    }

    @Test
    @DisplayName("put with null key throws IllegalArgumentException")
    void putNullKeyThrows() {
        assertThatThrownBy(() -> store.put(null, "val"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("key");
    }

    @Test
    @DisplayName("put with null value throws IllegalArgumentException")
    void putNullValueThrows() {
        assertThatThrownBy(() -> store.put("k", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("value");
    }

    @Test
    @DisplayName("overwrite existing key stores new value")
    void overwriteExistingKey() {
        store.put("k", "first");
        store.put("k", "second");
        assertThat(store.get("k")).contains("second");
        assertThat(store.getAll()).hasSize(1);
    }
}
