package learning.spring.aop.aspect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

/**
 * 模块二任务 2：{@link RateLimit} 滑动窗口切面测试。
 */
class RateLimitAspectTest {

    @Test
    void blocksWhenExceedingMaxWithinWindow() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.EPOCH);
        Clock clock = mutableUtcClock(now);
        RateLimitAspect aspect = new RateLimitAspect(new InMemorySlidingWindowLimiter(clock));
        CounterImpl target = new CounterImpl();
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(aspect);
        Counter proxied = factory.getProxy();

        assertEquals(1, proxied.hit());
        assertEquals(2, proxied.hit());
        assertThrows(RateLimitExceededException.class, proxied::hit);
        assertEquals(2, target.invocationCount());
    }

    @Test
    void allowsAgainAfterWindowSlides() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.EPOCH);
        Clock clock = mutableUtcClock(now);
        RateLimitAspect aspect = new RateLimitAspect(new InMemorySlidingWindowLimiter(clock));
        CounterImpl target = new CounterImpl();
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(aspect);
        Counter proxied = factory.getProxy();

        assertEquals(1, proxied.hit());
        assertEquals(2, proxied.hit());
        assertThrows(RateLimitExceededException.class, proxied::hit);
        now.set(Instant.EPOCH.plus(Duration.ofSeconds(11)));
        assertEquals(3, proxied.hit());
        assertEquals(3, target.invocationCount());
    }

    @Test
    void honorsAnnotationOnInterfaceOnly() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.EPOCH);
        Clock clock = mutableUtcClock(now);
        RateLimitAspect aspect = new RateLimitAspect(new InMemorySlidingWindowLimiter(clock));
        TokenGateImpl target = new TokenGateImpl();
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(aspect);
        TokenGate proxied = factory.getProxy();

        proxied.acquire();
        assertThrows(RateLimitExceededException.class, proxied::acquire);
        assertEquals(1, target.invocationCount());
    }

    private static Clock mutableUtcClock(AtomicReference<Instant> now) {
        ZoneId zone = ZoneOffset.UTC;
        return new Clock() {
            @Override
            public ZoneId getZone() {
                return zone;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return now.get();
            }
        };
    }

    interface Counter {
        @RateLimit(maxRequests = 2, window = 10, windowUnit = TimeUnit.SECONDS)
        int hit();
    }

    static final class CounterImpl implements Counter {
        private final AtomicInteger calls = new AtomicInteger();

        @Override
        public int hit() {
            return calls.incrementAndGet();
        }

        int invocationCount() {
            return calls.get();
        }
    }

    interface TokenGate {
        @RateLimit(maxRequests = 1, window = 60, windowUnit = TimeUnit.SECONDS)
        void acquire();
    }

    static final class TokenGateImpl implements TokenGate {
        private final AtomicInteger calls = new AtomicInteger();

        @Override
        public void acquire() {
            calls.incrementAndGet();
        }

        int invocationCount() {
            return calls.get();
        }
    }
}
