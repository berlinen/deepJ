package learning.concurrency.pool;

import org.junit.jupiter.api.Test;

import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class CompletableFutureDemoTest {

    @Test
    void simple_parallel_merge() {
        var pool = Executors.newFixedThreadPool(3);
        try {
            CompletableFutureDemo.UserPage page =
                    CompletableFutureDemo.loadUserPageSimple(
                            pool, () -> "p", () -> "r", () -> "l");
            assertEquals("p", page.profile());
            assertEquals("r", page.roles());
            assertEquals("l", page.lastLogin());
        } finally {
            pool.shutdown();
        }
    }

    @Test
    void timeout_falls_back_to_cache() {
        var pool = Executors.newFixedThreadPool(4);
        try {
            CompletableFutureDemo.UserPage page =
                    CompletableFutureDemo.loadUserPage(
                            pool,
                            () -> sleepAndReturn(500, "slow-p"),
                            () -> "r",
                            () -> "l",
                            () -> "cache-p",
                            () -> "r",
                            () -> "l",
                            50);
            assertEquals("cache-p", page.profile());
            assertEquals("r", page.roles());
            assertEquals("l", page.lastLogin());
        } finally {
            pool.shutdown();
        }
    }

    private static String sleepAndReturn(long ms, String v) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return v;
    }
}
