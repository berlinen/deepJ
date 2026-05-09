package learning.spring.aop.aspect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

/**
 * 模块二任务 2：{@link ApiCacheAble} 进程内缓存切面测试。
 */
class ApiCacheAspectTest {

    @Test
    void secondCallWithSameArgsDoesNotInvokeTargetAgain() {
        PricingImpl target = new PricingImpl();
        ApiCacheAspect aspect = new ApiCacheAspect();
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(aspect);
        Pricing proxied = factory.getProxy();

        assertEquals(30, proxied.quote(3));
        assertEquals(30, proxied.quote(3));
        assertEquals(1, target.invocationCount());
    }

    @Test
    void differentArgumentsProduceSeparateCacheEntries() {
        PricingImpl target = new PricingImpl();
        ApiCacheAspect aspect = new ApiCacheAspect();
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(aspect);
        Pricing proxied = factory.getProxy();

        assertEquals(30, proxied.quote(3));
        assertEquals(50, proxied.quote(5));
        assertEquals(2, target.invocationCount());
    }

    @Test
    void annotationOnInterfaceMethodIsHonored() {
        CatalogImpl target = new CatalogImpl();
        ApiCacheAspect aspect = new ApiCacheAspect();
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(aspect);
        Catalog proxied = factory.getProxy();

        assertEquals("book", proxied.topCategory());
        assertEquals("book", proxied.topCategory());
        assertEquals(1, target.invocationCount());
    }

    interface Pricing {
        @ApiCacheAble
        int quote(int qty);
    }

    static final class PricingImpl implements Pricing {
        private final AtomicInteger calls = new AtomicInteger();

        @Override
        public int quote(int qty) {
            calls.incrementAndGet();
            return qty * 10;
        }

        int invocationCount() {
            return calls.get();
        }
    }

    interface Catalog {
        @ApiCacheAble
        String topCategory();
    }

    static final class CatalogImpl implements Catalog {
        private final AtomicInteger calls = new AtomicInteger();

        @Override
        public String topCategory() {
            calls.incrementAndGet();
            return "book";
        }

        int invocationCount() {
            return calls.get();
        }
    }
}
