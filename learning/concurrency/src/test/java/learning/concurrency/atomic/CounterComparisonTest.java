package learning.concurrency.atomic;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

import static org.junit.jupiter.api.Assertions.*;

class CounterComparisonTest {

    @Test
    void both_reach_same_total() {
        long n = 10_000;
        AtomicLong al = new AtomicLong();
        LongAdder la = new LongAdder();
        CounterComparison.incrementAtomicLong(al, n);
        CounterComparison.incrementLongAdder(la, n);
        assertEquals(n, al.get());
        assertEquals(n, la.sum());
    }
}
