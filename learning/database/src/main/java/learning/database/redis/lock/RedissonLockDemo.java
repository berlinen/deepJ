package learning.database.redis.lock;

import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 分布式锁防重复提交（TARGET 模块三 · 任务 2）。
 *
 * <p>Key：{@code lock:submit:{userId}:{formType}}，非阻塞 {@code tryLock(0, lease, unit)}。</p>
 */
public final class RedissonLockDemo {

    private RedissonLockDemo() {
        throw new AssertionError("No instances.");
    }

    /**
     * 尝试获取提交锁。
     *
     * @param client Redisson 客户端
     * @param userId 用户 id
     * @param formType 表单类型
     * @param leaseSeconds 锁租约秒数
     * @return 是否获取成功
     */
    public static boolean trySubmitOnce(RedissonClient client, long userId, String formType, long leaseSeconds)
            throws InterruptedException {
        Objects.requireNonNull(client, "client");
        Objects.requireNonNull(formType, "formType");
        if (leaseSeconds <= 0) {
            throw new IllegalArgumentException("leaseSeconds must be positive");
        }
        String key = "lock:submit:" + userId + ":" + formType;
        RLock lock = client.getLock(key);
        return lock.tryLock(0, leaseSeconds, TimeUnit.SECONDS);
    }
}
