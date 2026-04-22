package learning.database.redis.cache;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/**
 * 抽象 Redis Hash 操作，便于单测替换为内存实现（TARGET 模块三 · 权限缓存）。
 */
public interface HashCache {

    /**
     * 覆盖写入整个 Hash（演示用：先 del 再 hset 亦可，由实现决定）。
     */
    void hsetAll(String key, Map<String, String> fields);

    Optional<Map<String, String>> hgetAll(String key);

    void unlink(String key);

    void expire(String key, Duration ttl);
}
