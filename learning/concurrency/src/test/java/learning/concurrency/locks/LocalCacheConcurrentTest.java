package learning.concurrency.locks;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link LocalCache} 多线程读写压测：验证读写锁下无数据竞争导致的异常终止。
 */
class LocalCacheConcurrentTest {

    @Test
    void many_threads_put_and_get_without_corruption() throws Exception {
        Duration ttl = Duration.ofMinutes(5);
        LocalCache<Integer, Integer> cache =
                new LocalCache<>(ttl, java.time.Clock.systemUTC(), Executors.newSingleThreadScheduledExecutor());
        try {
            int nThreads = 32;
            ExecutorService pool = Executors.newFixedThreadPool(nThreads);
            CountDownLatch start = new CountDownLatch(1);
            CountDownLatch done = new CountDownLatch(nThreads);
            AtomicInteger errors = new AtomicInteger();
            for (int t = 0; t < nThreads; t++) {
                final int tid = t;
                pool.submit(
                        () -> {
                            try {
                                start.await();
                                for (int i = 0; i < 2_000; i++) {
                                    int key = (tid + i) % 128;
                                    if ((i & 1) == 0) {
                                        cache.put(key, key);
                                    } else {
                                        Integer v = cache.get(key);
                                        if (v != null && !v.equals(key)) {
                                            errors.incrementAndGet();
                                        }
                                    }
                                }
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                                errors.incrementAndGet();
                            } finally {
                                done.countDown();
                            }
                        });
            }
            start.countDown();
            assertTrue(done.await(60, TimeUnit.SECONDS), "workers should finish");
            pool.shutdown();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
            assertEquals(0, errors.get(), "inconsistent read for own key");
        } finally {
            cache.shutdown();
        }
    }
}
