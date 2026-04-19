package learning.concurrency.atomic;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * {@link AtomicLong} 与 {@link LongAdder} 对比（阶段三 · 模块二）。
 *
 * <p>高并发累加场景下，{@link LongAdder} 通常通过分段降低竞争；{@link AtomicLong} 单变量 CAS 更直观。</p>
 */
public final class CounterComparison {

    private CounterComparison() {
        throw new AssertionError("No instances.");
    }

    /**
     * 使用 {@link AtomicLong} 累加。
     *
     * @param counter 计数器（非空）
     * @param iterations 次数（&gt;= 0）
     */
    public static void incrementAtomicLong(AtomicLong counter, long iterations) {
        for (long i = 0; i < iterations; i++) {
            counter.incrementAndGet();
        }
    }

    /**
     * 使用 {@link LongAdder} 累加。
     *
     * @param adder 累加器（非空）
     * @param iterations 次数（&gt;= 0）
     */
    public static void incrementLongAdder(LongAdder adder, long iterations) {
        for (long i = 0; i < iterations; i++) {
            adder.increment();
        }
    }
}
