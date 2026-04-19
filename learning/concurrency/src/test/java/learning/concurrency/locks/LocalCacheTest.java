package learning.concurrency.locks;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class LocalCacheTest {

    @Test
    void get_put_and_ttl() throws Exception {
        LocalCache<String, String> cache =
                new LocalCache<>(Duration.ofMillis(80), java.time.Clock.systemUTC(), Executors.newSingleThreadScheduledExecutor());
        try {
            cache.put("k", "v");
            assertEquals("v", cache.get("k"));
            Thread.sleep(150);
            assertNull(cache.get("k"));
        } finally {
            cache.shutdown();
        }
    }
}
