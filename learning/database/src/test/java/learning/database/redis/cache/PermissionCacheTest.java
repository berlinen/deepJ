package learning.database.redis.cache;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PermissionCacheTest {

    @Test
    void cache_round_trip() {
        InMemoryHashCache hash = new InMemoryHashCache();
        PermissionCache cache = new PermissionCache(hash, 10_000, 0.01);
        cache.rememberUserId(1L);
        cache.cachePermissions(1L, Map.of("user:read", "读用户"), Duration.ofMinutes(30));
        Map<String, String> cached = cache.getCachedPermissions(1L).orElseThrow();
        assertEquals("读用户", cached.get("user:read"));
    }

    @Test
    void bloom_short_circuits_unknown_user() {
        InMemoryHashCache hash = new InMemoryHashCache();
        PermissionCache cache = new PermissionCache(hash, 10_000, 0.01);
        assertTrue(cache.getCachedPermissions(99L).isEmpty());
        assertTrue(cache.bloomFalseShortCircuits() >= 1L);
    }

    @Test
    void invalidate_removes_hash() {
        InMemoryHashCache hash = new InMemoryHashCache();
        PermissionCache cache = new PermissionCache(hash, 10_000, 0.01);
        cache.cachePermissions(2L, Map.of("k", "v"), Duration.ofMinutes(5));
        cache.invalidate(2L);
        assertTrue(cache.getCachedPermissions(2L).isEmpty());
    }
}
