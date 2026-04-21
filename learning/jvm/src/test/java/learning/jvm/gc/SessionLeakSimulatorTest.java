package learning.jvm.gc;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SessionLeakSimulatorTest {

    @AfterEach
    void tearDown() {
        SessionLeakSimulator.resetForTests();
    }

    @Test
    void register_increments_session_count() {
        SessionLeakSimulator.register("s1", new byte[16]);
        SessionLeakSimulator.register("s2", new byte[16]);
        assertEquals(2, SessionLeakSimulator.sessionCount());
    }
}
