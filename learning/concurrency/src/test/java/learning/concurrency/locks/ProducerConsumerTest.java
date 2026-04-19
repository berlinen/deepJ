package learning.concurrency.locks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProducerConsumerTest {

    private static final int N = 100;
    private static final int EXPECTED_SUM = (N - 1) * N / 2;

    @Test
    void wait_notify_buffer() throws Exception {
        assertEquals(
                EXPECTED_SUM,
                ProducerConsumer.transferSum(new ProducerConsumer.WaitNotifyBuffer(8), N));
    }

    @Test
    void lock_condition_buffer() throws Exception {
        assertEquals(
                EXPECTED_SUM,
                ProducerConsumer.transferSum(new ProducerConsumer.LockConditionBuffer(8), N));
    }

    @Test
    void blocking_queue_buffer() throws Exception {
        assertEquals(
                EXPECTED_SUM,
                ProducerConsumer.transferSum(new ProducerConsumer.BlockingQueueBuffer(8), N));
    }
}
