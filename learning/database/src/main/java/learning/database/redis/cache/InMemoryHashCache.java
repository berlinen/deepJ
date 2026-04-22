package learning.database.redis.cache;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 进程内 Hash 缓存，用于测试与本地演练（非 Redis 协议实现）。
 */
public final class InMemoryHashCache implements HashCache {

    // 存真正的数据：key -> { field: value }
    private final ConcurrentHashMap<String, Map<String, String>> store = new ConcurrentHashMap<>();

    // 存过期时间：key -> 过期时间点
    private final ConcurrentHashMap<String, Instant> expiry = new ConcurrentHashMap<>();

    @Override
    public void hsetAll(String key, Map<String, String> fields) {
        expireIfNeeded(key); // 先检查过期
        store.put(key, new ConcurrentHashMap<>(fields));
    }

    // 存一个Hash 结构
    @Override
    public Optional<Map<String, String>> hgetAll(String key) {
        expireIfNeeded(key);
        Map<String, String> map = store.get(key);
        if (map == null || map.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(Collections.unmodifiableMap(map));
    }

    // 删除一个Hash 结构
    @Override
    public void unlink(String key) {
        store.remove(key); // 删除数据
        expiry.remove(key); // 删除过期时间
    }

    // 设置过期时间
    @Override
    public void expire(String key, Duration ttl) {
        expiry.put(key, Instant.now().plus(ttl));
    }

    // 检查过期时间
    private void expireIfNeeded(String key) {
        Instant until = expiry.get(key);
        if (until != null && Instant.now().isAfter(until)) {
            store.remove(key);
            expiry.remove(key);
        }
    }
}
