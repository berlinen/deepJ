package learning.concurrency.pool;

import org.junit.jupiter.api.Test;

import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class ThreadPoolConfigTest {

    @Test
    void business_pool_runs_task() throws Exception {
        ThreadPoolExecutor pool = ThreadPoolConfig.businessPool();
        try {
            AtomicBoolean ran = new AtomicBoolean();
            pool.submit(
                            () -> {
                                ran.set(true);
                            })
                    .get();
            assertTrue(ran.get());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void scheduled_pool_can_schedule() throws Exception {
        var pool = ThreadPoolConfig.scheduledPool();
        try {
            AtomicBoolean ran = new AtomicBoolean();
            pool.schedule(() -> ran.set(true), 30, java.util.concurrent.TimeUnit.MILLISECONDS).get();
            assertTrue(ran.get());
        } finally {
            pool.shutdownNow();
        }
    }
}
