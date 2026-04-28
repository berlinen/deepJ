package learning.spring.aop.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * 模块二任务 1：JDK 动态代理事务包装的行为测试。
 */
class TransactionProxyTest {

    @Test
    void successPathCommits() {
        TransactionJournal journal = new TransactionJournal();
        OrderService raw = new OrderServiceImpl();
        OrderService proxied = TransactionProxyFactory.create(OrderService.class, raw, journal);

        proxied.place(false);

        assertEquals(List.of("BEGIN", "COMMIT"), journal.events());
    }

    @Test
    void failurePathRollbacksAndPropagates() {
        TransactionJournal journal = new TransactionJournal();
        OrderService raw = new OrderServiceImpl();
        OrderService proxied = TransactionProxyFactory.create(OrderService.class, raw, journal);

        assertThrows(IllegalStateException.class, () -> proxied.place(true));

        assertEquals(List.of("BEGIN", "ROLLBACK"), journal.events());
    }

    @Test
    void returnValuePassedThrough() {
        TransactionJournal journal = new TransactionJournal();
        OrderService proxied =
                TransactionProxyFactory.create(OrderService.class, new OrderServiceImpl(), journal);

        assertEquals("OK", proxied.status());
        assertEquals(List.of("BEGIN", "COMMIT"), journal.events());
    }

    @Test
    void rejectsNonInterfaceType() {
        TransactionJournal journal = new TransactionJournal();
        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> TransactionProxyFactory.create(OrderServiceImpl.class, new OrderServiceImpl(), journal));
        assertEquals("iface must be an interface: learning.spring.aop.proxy.OrderServiceImpl", ex.getMessage());
    }
}
