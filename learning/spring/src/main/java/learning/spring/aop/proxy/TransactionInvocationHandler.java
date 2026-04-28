package learning.spring.aop.proxy;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * JDK 动态代理 {@link InvocationHandler}：在目标方法前后包装 begin → commit / rollback。
 *
 * <p>对齐 {@code learning/spring/TARGET.md} 模块二任务 1（手写事务代理，理解 invoke 流程）。</p>
 */
public final class TransactionInvocationHandler implements InvocationHandler {
    private final Object target;
    private final TransactionJournal journal;

    /**
     * @param target  被代理的真实对象（通常为接口实现类）
     * @param journal 事务日志，用于教学演示与测试断言
     */
    public TransactionInvocationHandler(Object target, TransactionJournal journal) {
        this.target = Objects.requireNonNull(target, "target");
        this.journal = Objects.requireNonNull(journal, "journal");
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        journal.begin();
        try {
            Object result = method.invoke(target, args == null ? new Object[0] : args);
            journal.commit();
            return result;
        } catch (InvocationTargetException e) {
            journal.rollback();
            Throwable cause = e.getCause();
            if (cause != null) {
                throw cause;
            }
            throw e;
        } catch (Throwable t) {
            journal.rollback();
            throw t;
        }
    }
}
