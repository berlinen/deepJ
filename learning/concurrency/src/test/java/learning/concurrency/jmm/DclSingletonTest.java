package learning.concurrency.jmm;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class DclSingletonTest {

    @AfterEach
    void tearDown() {
        DclSingleton.resetForTest();
    }

    @Test
    void same_instance() {
        assertSame(DclSingleton.getInstance(), DclSingleton.getInstance());
    }

    @Test
    void concurrent_get_instance_is_same() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(16);
        List<Future<DclSingleton>> futures = new ArrayList<>();
        for (int i = 0; i < 256; i++) {
            futures.add(pool.submit(DclSingleton::getInstance));
        }
        DclSingleton first = null;
        for (Future<DclSingleton> f : futures) {
            DclSingleton inst = f.get();
            if (first == null) {
                first = inst;
            } else {
                assertSame(first, inst);
            }
        }
        pool.shutdown();
    }
}
