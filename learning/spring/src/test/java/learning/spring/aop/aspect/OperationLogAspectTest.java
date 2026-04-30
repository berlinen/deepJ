package learning.spring.aop.aspect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

/**
 * 模块二任务 2：OperationLog 切面行为测试。
 */
class OperationLogAspectTest {

    @Test
    void recordsMethodAndArgumentsAndResult() {
        InMemoryOperationLogSink sink = new InMemoryOperationLogSink();
        OperationLogAspect aspect = new OperationLogAspect(sink, () -> "mentor");
        AspectJProxyFactory factory = new AspectJProxyFactory(new DemoServiceImpl());
        factory.addAspect(aspect);
        DemoService proxied = factory.getProxy();

        String result = proxied.createOrder("A-100", 2);

        assertEquals("ORDER-A-100-2", result);
        assertEquals(1, sink.entries().size());
        OperationLogEntry entry = sink.entries().getFirst();
        assertEquals("mentor", entry.operator());
        assertEquals("DemoService.createOrder", entry.method());
        assertEquals(List.of("A-100", 2), entry.arguments());
        assertEquals("ORDER-A-100-2", entry.returnValue());
        assertNotNull(entry.timestamp());
    }

    @Test
    void supportsAnnotationOnInterfaceMethodOnly() {
        InMemoryOperationLogSink sink = new InMemoryOperationLogSink();
        OperationLogAspect aspect = new OperationLogAspect(sink, () -> "mentor");
        AspectJProxyFactory factory = new AspectJProxyFactory(new InterfaceOnlyServiceImpl());
        factory.addAspect(aspect);
        InterfaceOnlyService proxied = factory.getProxy();

        proxied.sync("u-1");

        assertEquals(1, sink.entries().size());
        assertEquals("InterfaceOnlyService.sync", sink.entries().getFirst().method());
    }

    interface DemoService {
        @OperationLog
        String createOrder(String orderNo, int quantity);
    }

    static final class DemoServiceImpl implements DemoService {
        @Override
        @OperationLog
        public String createOrder(String orderNo, int quantity) {
            return "ORDER-" + orderNo + "-" + quantity;
        }
    }

    static final class InMemoryOperationLogSink implements OperationLogSink {
        private final List<OperationLogEntry> entries = new ArrayList<>();

        @Override
        public void save(OperationLogEntry entry) {
            entries.add(entry);
        }

        List<OperationLogEntry> entries() {
            return entries;
        }
    }

    interface InterfaceOnlyService {
        @OperationLog
        void sync(String userId);
    }

    static final class InterfaceOnlyServiceImpl implements InterfaceOnlyService {
        @Override
        public void sync(String userId) {}
    }
}
