package learning.spring.aop.aspect;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 进程内滑动窗口计数器：同一 key 在时间窗口内最多允许 {@code maxRequests} 次成功占位。
 */
public final class InMemorySlidingWindowLimiter {

    private final ConcurrentMap<String, Deque<Instant>> windows = new ConcurrentHashMap<>();
    private final Clock clock;

    /**
     * @param clock 时钟（测试可注入固定/步进时钟）
     */
    public InMemorySlidingWindowLimiter(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * 尝试在窗口内占用一次配额；成功则记录当前时刻并返回 true，否则返回 false。
     *
     * @param key          限流维度键
     * @param maxRequests  窗口内最大次数
     * @param window       窗口长度
     * @return 是否允许本次调用
     */
    public boolean tryAcquire(String key, int maxRequests, Duration window) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(window, "window");
        if (maxRequests <= 0) {
            throw new IllegalArgumentException("maxRequests must be positive");
        }
        if (window.isNegative() || window.isZero()) {
            throw new IllegalArgumentException("window must be positive");
        }
        Instant now = clock.instant();
        Instant cutoff = now.minus(window);
        Deque<Instant> deque = windows.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst().isBefore(cutoff)) {
                deque.pollFirst();
            }
            if (deque.size() >= maxRequests) {
                return false;
            }
            deque.addLast(now);
            return true;
        }
    }
}
