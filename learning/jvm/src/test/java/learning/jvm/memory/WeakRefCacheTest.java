package learning.jvm.memory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WeakRefCacheTest {

    @Test
    void put_and_get_round_trip() {
        WeakRefCache<String, String> cache = new WeakRefCache<>();
        cache.put("k", "v");
        assertEquals("v", cache.get("k"));
        assertEquals(1, cache.size());
    }

    @Test
    void null_key_rejected() {
        WeakRefCache<String, String> cache = new WeakRefCache<>();
        org.junit.jupiter.api.Assertions.assertThrows(NullPointerException.class, () -> cache.put(null, "x"));
        org.junit.jupiter.api.Assertions.assertThrows(NullPointerException.class, () -> cache.get(null));
    }

    @Test
    void null_value_allowed() {
        WeakRefCache<String, String> cache = new WeakRefCache<>();
        cache.put("k", null);
        assertNull(cache.get("k"));
    }
}
