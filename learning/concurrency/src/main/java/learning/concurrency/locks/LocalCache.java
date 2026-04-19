package learning.concurrency.locks;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * 基于 {@link ReentrantReadWriteLock} 的本地缓存（阶段三 · 模块二），支持 TTL。
 *
 * <p>
 * 读操作共享锁；写操作独占锁。过期清理由定时任务触发。
 * </p>
 *
 * @param <K> 键类型
 * @param <V> 值类型
 */
public final class LocalCache<K, V> {

    private static final class Entry<V> {
        private final V value;
        private final Instant expireAt;

        private Entry(V value, Instant expireAt) {
            this.value = value;
            this.expireAt = expireAt;
        }

        private boolean expired(Instant now) {
            return !expireAt.isAfter(now);
        }
    }

    private final Map<K, Entry<V>> map = new HashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private final Lock readLock = lock.readLock();
    private final Lock writeLock = lock.writeLock();
    private final Duration ttl;
    private final Clock clock;
    private final ScheduledExecutorService scheduler;

    /**
     * @param ttl 存活时间（必须 &gt; 0）
     */
    public LocalCache(Duration ttl) {
        this(ttl, Clock.systemUTC(),
                Executors.newSingleThreadScheduledExecutor(r -> new Thread(r, "local-cache-expire")));
    }

    /**
     * @param ttl       存活时间（必须 &gt; 0）
     * @param clock     时钟（可注入用于测试）
     * @param scheduler 定时器（由调用方关闭，或 {@link #LocalCache(Duration)} 使用内置单线程调度器）
     */
    public LocalCache(Duration ttl, Clock clock, ScheduledExecutorService scheduler) {
        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("ttl must be positive");
        }
        this.ttl = ttl;
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler must not be null");
        this.scheduler.scheduleAtFixedRate(this::expireEntries, ttl.toMillis(), ttl.toMillis(), TimeUnit.MILLISECONDS);
    }

    /**
     * @param key   键（非空）
     * @param value 值（可为 null，表示缓存 null）
     */
    public void put(K key, V value) {
        Objects.requireNonNull(key, "key must not be null");
        Instant expireAt = clock.instant().plus(ttl);
        writeLock.lock();
        try {
            map.put(key, new Entry<>(value, expireAt));
        } finally {
            writeLock.unlock();
        }
    }

    /**
     * @param key 键（非空）
     * @return 值；不存在或已过期返回 {@code null}
     */
    public V get(K key) {
        Objects.requireNonNull(key, "key must not be null");
        Instant now = clock.instant();
        readLock.lock();
        try {
            Entry<V> e = map.get(key);
            if (e == null) {
                return null;
            }
            if (!e.expired(now)) {
                return e.value;
            }
        } finally {
            readLock.unlock();
        }

        writeLock.lock();
        try {
            Entry<V> e = map.get(key);
            if (e == null) {
                return null;
            }
            if (e.expired(clock.instant())) {
                map.remove(key);
                return null;
            }
            return e.value;
        } finally {
            writeLock.unlock();
        }
    }

    /**
     * @return 当前缓存条目数（不含已过期但未清理的条目）
     */
    public int size() {
        readLock.lock();
        try {
            return map.size();
        } finally {
            readLock.unlock();
        }
    }

    /**
     * 关闭定时清理线程。
     */
    public void shutdown() {
        scheduler.shutdown();
    }

    private void expireEntries() {
        writeLock.lock();
        try {
            Instant now = clock.instant();
            map.entrySet().removeIf(e -> e.getValue().expired(now));
        } finally {
            writeLock.unlock();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        // 缓存 3 秒过期
        LocalCache<String, String> cache = new LocalCache<>(Duration.ofSeconds(3));

        // 存数据
        cache.put("name", "张三");

        // 读数据（读锁）
        System.out.println(cache.get("name")); // 张三

        // 等 4 秒，过期
        Thread.sleep(4000);

        // 没了
        System.out.println(cache.get("name")); // null
    }
}
