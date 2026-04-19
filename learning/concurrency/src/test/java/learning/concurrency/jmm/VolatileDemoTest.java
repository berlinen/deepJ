package learning.concurrency.jmm;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class VolatileDemoTest {

    @Test
    void reader_sees_ready_after_signal() throws Exception {
        VolatileDemo demo = new VolatileDemo();
        CountDownLatch started = new CountDownLatch(1);
        Thread t =
                new Thread(
                        () -> {
                            started.countDown();
                            try {
                                assertTrue(demo.awaitReady(2, TimeUnit.SECONDS));
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                                fail(e);
                            }
                        });
        t.start();
        assertTrue(started.await(2, TimeUnit.SECONDS));
        Thread.sleep(20);
        demo.signalReady();
        t.join(3_000);
    }
}
