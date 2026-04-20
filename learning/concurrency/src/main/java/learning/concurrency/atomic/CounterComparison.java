package learning.concurrency.atomic;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * {@link AtomicLong} 与 {@link LongAdder} 对比（阶段三 · 模块二）。
 *
 * <p>
 * 高并发累加场景下，{@link LongAdder} 通常通过分段降低竞争；{@link AtomicLong} 单变量 CAS 更直观。
 * </p>
 */
public final class CounterComparison {

    private CounterComparison() {
        throw new AssertionError("No instances.");
    }

    /**
     * 使用 {@link AtomicLong} 累加。
     *
     * @param counter    计数器（非空）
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
     * @param adder      累加器（非空）
     * @param iterations 次数（&gt;= 0）
     */
    public static void incrementLongAdder(LongAdder adder, long iterations) {
        for (long i = 0; i < iterations; i++) {
            adder.increment();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        int threadCount = 10; // 10个线程
        long times = 1000000; // 每个线程加 100万

        AtomicLong atomicLong = new AtomicLong();
        LongAdder longAdder = new LongAdder();

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        // 测试 AtomicLong
        long start1 = System.currentTimeMillis();
        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> CounterComparison.incrementAtomicLong(atomicLong, times));
        }
        executor.shutdown();
        while (!executor.isTerminated()) {
        }
        long end1 = System.currentTimeMillis();
        System.out.println("AtomicLong 结果: " + atomicLong.get());
        System.out.println("AtomicLong 耗时: " + (end1 - start1) + "ms\n");

        // 测试 LongAdder
        executor = Executors.newFixedThreadPool(threadCount);
        long start2 = System.currentTimeMillis();
        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> CounterComparison.incrementLongAdder(longAdder, times));
        }
        executor.shutdown();
        while (!executor.isTerminated()) {
        }
        long end2 = System.currentTimeMillis();
        System.out.println("LongAdder 结果: " + longAdder.sum());
        System.out.println("LongAdder 耗时: " + (end2 - start2) + "ms");
    }
}
