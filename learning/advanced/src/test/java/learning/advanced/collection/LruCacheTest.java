package learning.advanced.collection;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("LruCache")
class LruCacheTest {

    @Test
    void evicts_eldest_when_over_capacity() {
        LruCache<String, Integer> cache = new LruCache<>(2);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("c", 3);
        assertFalse(cache.containsKey("a"));
        assertEquals(2, cache.size());
        assertEquals(2, cache.get("b"));
        assertEquals(3, cache.get("c"));
    }

    @Test
    void get_updates_recency() {
        LruCache<String, Integer> cache = new LruCache<>(2);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.get("a");
        cache.put("c", 3);
        assertTrue(cache.containsKey("a"));
        assertFalse(cache.containsKey("b"));
    }

    @Test
    void null_key_put_get_throws() {
        LruCache<String, Integer> cache = new LruCache<>(1);
        assertThrows(NullPointerException.class, () -> cache.put(null, 1));
        assertThrows(NullPointerException.class, () -> cache.get(null));
    }

    @Test
    void invalid_capacity_throws() {
        assertThrows(IllegalArgumentException.class, () -> new LruCache<String, Integer>(0));
    }
}
