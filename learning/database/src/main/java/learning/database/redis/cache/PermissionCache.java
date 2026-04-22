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

    private final HashCache hashCache;  // 缓存（本地/Redis都可以）
    private final BloomFilter<Long> userBloom; // 布隆过滤器：存用户ID
    private final LongAdder bloomFalseShortCircuit = new LongAdder(); // 统计：多少次被布隆过滤器拦截

    public PermissionCache(HashCache hashCache, int expectedInsertions, double fpp) {
        this.hashCache = Objects.requireNonNull(hashCache, "hashCache");
        // 创建布隆过滤器：存储Long类型的userId
        // expectedInsertions：预计存多少用户  fpp：错误率（越小越占空间，如 0.01）
        this.userBloom = BloomFilter.create(Funnels.longFunnel(), expectedInsertions, fpp);
    }

    /**
     * 将用户 id 记入布隆过滤器（通常在注册或登录校验通过后调用）。
     */
    public void rememberUserId(long userId) {
        userBloom.put(userId); // 用户ID写入布隆过滤器
    }

    /**
     * 写入权限 Hash 并设置 TTL。
     */
    public void cachePermissions(long userId, Map<String, String> permissionFields, Duration ttl) {
        Objects.requireNonNull(permissionFields, "permissionFields");
        rememberUserId(userId); // 先写布隆
        String key = key(userId);
        hashCache.hsetAll(key, permissionFields); // 写缓存Hash
        hashCache.expire(key, ttl);  // 设置过期时间
    }

    /**
     * 读取缓存；若布隆判定用户不可能存在，返回空 Optional，并计数短路次数（便于观测）。
     */
    public Optional<Map<String, String>> getCachedPermissions(long userId) {
         // 第一步：布隆过滤器判断是否不存在
        if (!userBloom.mightContain(userId)) {
            bloomFalseShortCircuit.increment();
            return Optional.empty();
        }
        // 布隆说可能存在 → 查缓存
        return hashCache.hgetAll(key(userId)); // 查缓存Hash
    }

    /** 权限变更时删除缓存（主动失效）。 */
    public void invalidate(long userId) {
        // 第二步：删除缓存
        hashCache.unlink(key(userId));
    }

    public long bloomFalseShortCircuits() {
        // 第三步：返回布隆过滤器拦截次数
        return bloomFalseShortCircuit.sum();
    }

    private static String key(long userId) {
        // 生成缓存Key：user:perm:{userId}
        return KEY_PREFIX + userId;
    }

    public static void main(String[] args) {
        // 1. 构造本地缓存（模拟 Redis）
        HashCache hashCache = new InMemoryHashCache();

        // 2. 构造权限缓存：布隆过滤器预期 1000 个用户，误判率 0.01
        PermissionCache cache = new PermissionCache(hashCache, 1000, 0.01);

        // 3. 模拟一个用户：userId=100
        long userId = 100;
        Map<String, String> permissions = Map.of(
                "user:list", "查看用户列表",
                "user:edit", "编辑用户",
                "order:query", "查询订单"
        );

        // 4. 写入缓存（会自动把 userId 加入布隆）
        cache.cachePermissions(userId, permissions, Duration.ofMinutes(10));
        System.out.println("用户权限已缓存");

        // 5. 正常查询：存在的用户
        System.out.println("\n=== 查询 userId=100 ===");
        cache.getCachedPermissions(userId).ifPresent(perm -> {
            System.out.println("权限：" + perm);
        });

        // 6. 查询一个【根本不存在】的用户
        System.out.println("\n=== 查询 userId=9999（不存在）===");
        cache.getCachedPermissions(9999L).ifPresentOrElse(
                perm -> System.out.println("查到权限：" + perm),
                () -> System.out.println("未查到，已被布隆过滤器短路拦截")
        );

        // 7. 查看布隆拦截次数
        System.out.println("\n布隆过滤器拦截次数：" + cache.bloomFalseShortCircuits());

        // 8. 删除缓存
        cache.invalidate(userId);
        System.out.println("\n缓存已删除");

        // 9. 再次查询（已删除）
        System.out.println("=== 再次查询 userId=100 ===");
        cache.getCachedPermissions(userId).ifPresentOrElse(
                perm -> System.out.println("存在：" + perm),
                () -> System.out.println("缓存已失效")
        );
    }
}
