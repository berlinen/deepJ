package learning.database.redis.cache;

import com.google.common.hash.BloomFilter;
import com.google.common.hash.Funnels;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.LongAdder;

/**
 * RBAC 权限缓存（TARGET 模块三 · 任务 1，Cache-Aside 简化版）。
 *
 * <p>Key：{@code user:perm:{userId}}，字段为权限码 → 描述（演示）。布隆过滤器用于「可能存在」的用户 id：
 * 若 {@code mightContain == false}，可短路避免打穿到 DB（演示前提：过滤器已预热合法用户）。</p>
 */
public final class PermissionCache {

    static final String KEY_PREFIX = "user:perm:";

    private final HashCache hashCache;
    private final BloomFilter<Long> userBloom;
    private final LongAdder bloomFalseShortCircuit = new LongAdder();

    public PermissionCache(HashCache hashCache, int expectedInsertions, double fpp) {
        this.hashCache = Objects.requireNonNull(hashCache, "hashCache");
        this.userBloom = BloomFilter.create(Funnels.longFunnel(), expectedInsertions, fpp);
    }

    /**
     * 将用户 id 记入布隆过滤器（通常在注册或登录校验通过后调用）。
     */
    public void rememberUserId(long userId) {
        userBloom.put(userId);
    }

    /**
     * 写入权限 Hash 并设置 TTL。
     */
    public void cachePermissions(long userId, Map<String, String> permissionFields, Duration ttl) {
        Objects.requireNonNull(permissionFields, "permissionFields");
        rememberUserId(userId);
        String key = key(userId);
        hashCache.hsetAll(key, permissionFields);
        hashCache.expire(key, ttl);
    }

    /**
     * 读取缓存；若布隆判定用户不可能存在，返回空 Optional，并计数短路次数（便于观测）。
     */
    public Optional<Map<String, String>> getCachedPermissions(long userId) {
        if (!userBloom.mightContain(userId)) {
            bloomFalseShortCircuit.increment();
            return Optional.empty();
        }
        return hashCache.hgetAll(key(userId));
    }

    /** 权限变更时删除缓存（主动失效）。 */
    public void invalidate(long userId) {
        hashCache.unlink(key(userId));
    }

    public long bloomFalseShortCircuits() {
        return bloomFalseShortCircuit.sum();
    }

    private static String key(long userId) {
        return KEY_PREFIX + userId;
    }
}
