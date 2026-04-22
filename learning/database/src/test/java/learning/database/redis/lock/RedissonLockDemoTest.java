package learning.database.redis.lock;

import org.junit.jupiter.api.Test;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RedissonLockDemoTest {

    @Test
    void try_submit_when_lock_acquired() throws Exception {
        RedissonClient client = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        when(client.getLock(anyString())).thenReturn(lock);
        when(lock.tryLock(eq(0L), eq(5L), eq(TimeUnit.SECONDS))).thenReturn(true);
        assertTrue(RedissonLockDemo.trySubmitOnce(client, 7L, "order", 5));
    }

    @Test
    void try_submit_when_lock_busy() throws Exception {
        RedissonClient client = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        when(client.getLock(anyString())).thenReturn(lock);
        when(lock.tryLock(eq(0L), eq(5L), eq(TimeUnit.SECONDS))).thenReturn(false);
        assertFalse(RedissonLockDemo.trySubmitOnce(client, 7L, "order", 5));
    }
}
