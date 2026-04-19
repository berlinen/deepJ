package learning.concurrency.locks;

import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParallelDataLoaderTest {

    @Test
    void count_down_latch_merges_three_payloads() throws Exception {
        ParallelDataLoader.Loader u = () -> "user:1";
        ParallelDataLoader.Loader r = () -> "roles:A,B";
        ParallelDataLoader.Loader p = () -> "perm:read,write";
        ParallelDataLoader.PermissionTree tree = ParallelDataLoader.loadWithCountDownLatch(u, r, p);
        assertEquals("user:1|roles:A,B|perm:read,write", tree.summary());
    }

    @Test
    void completable_future_matches_latch_result() {
        ExecutorService ex = Executors.newFixedThreadPool(3);
        try {
            ParallelDataLoader.Loader u = () -> "user:1";
            ParallelDataLoader.Loader r = () -> "roles:A,B";
            ParallelDataLoader.Loader p = () -> "perm:read,write";
            ParallelDataLoader.PermissionTree cf =
                    ParallelDataLoader.loadWithCompletableFuture(ex, u, r, p);
            assertEquals("user:1|roles:A,B|perm:read,write", cf.summary());
        } finally {
            ex.shutdown();
        }
    }
}
