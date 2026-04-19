package learning.concurrency.locks;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SemaphoreConnectionPoolTest {

    @Test
    void acquire_release_restores_available_permits() throws Exception {
        SemaphoreConnectionPool pool = new SemaphoreConnectionPool(3);
        assertEquals(3, pool.availablePermits());
        SemaphoreConnectionPool.Connection c1 = pool.acquire();
        assertEquals(2, pool.availablePermits());
        SemaphoreConnectionPool.Connection c2 = pool.acquire();
        assertEquals(1, pool.availablePermits());
        pool.release(c1);
        assertEquals(2, pool.availablePermits());
        pool.release(c2);
        assertEquals(3, pool.availablePermits());
        pool.acquire();
        pool.acquire();
        pool.acquire();
        assertEquals(0, pool.availablePermits());
    }

    @Test
    void tryAcquire_times_out_when_pool_exhausted() throws Exception {
        SemaphoreConnectionPool pool = new SemaphoreConnectionPool(1);
        SemaphoreConnectionPool.Connection c = pool.acquire();
        assertEquals(0, pool.availablePermits());
        Optional<SemaphoreConnectionPool.Connection> extra =
                pool.tryAcquire(50, TimeUnit.MILLISECONDS);
        assertTrue(extra.isEmpty());
        pool.release(c);
        Optional<SemaphoreConnectionPool.Connection> again =
                pool.tryAcquire(1, TimeUnit.SECONDS);
        assertTrue(again.isPresent());
        pool.release(again.get());
    }

    @Test
    void concurrent_borrowers_never_exceed_max_size() throws Exception {
        int max = 4;
        SemaphoreConnectionPool pool = new SemaphoreConnectionPool(max);
        int workers = 16;
        ExecutorService ex = Executors.newFixedThreadPool(workers);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(workers);
        AtomicInteger maxObservedAvailable = new AtomicInteger(Integer.MAX_VALUE);
        AtomicInteger violations = new AtomicInteger();
        for (int i = 0; i < workers; i++) {
            ex.submit(
                    () -> {
                        try {
                            start.await();
                            for (int r = 0; r < 200; r++) {
                                SemaphoreConnectionPool.Connection c = pool.acquire();
                                int avail = pool.availablePermits();
                                maxObservedAvailable.getAndUpdate(prev -> Math.min(prev, avail));
                                if (avail < 0 || avail > max) {
                                    violations.incrementAndGet();
                                }
                                pool.release(c);
                            }
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            violations.incrementAndGet();
                        } finally {
                            done.countDown();
                        }
                    });
        }
        start.countDown();
        assertTrue(done.await(60, TimeUnit.SECONDS));
        ex.shutdown();
        assertTrue(ex.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(0, violations.get());
        assertTrue(maxObservedAvailable.get() >= 0);
    }
}
