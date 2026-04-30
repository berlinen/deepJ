package learning.spring.aop.proxy;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * JDK 动态代理 {@link InvocationHandler}：在目标方法前后包装 begin → commit / rollback。
 *
 * <p>
 * 对齐 {@code learning/spring/TARGET.md} 模块二任务 1（手写事务代理，理解 invoke 流程）。
 * </p>
 */
public final class TransactionInvocationHandler implements InvocationHandler {
    private final Object target; // 真正的目标对象（业务类）
    private final TransactionJournal journal; // 事务日志（记录 begin/commit/rollback）

    /**
     * @param target  被代理的真实对象（通常为接口实现类）
     * @param journal // 事务操作工具
     */
    public TransactionInvocationHandler(Object target, TransactionJournal journal) {
        this.target = Objects.requireNonNull(target, "target");
        this.journal = Objects.requireNonNull(journal, "journal");
    }

    // proxy：生成的代理对象（不用管）
    // method：当前正在执行的目标方法
    // args：当前正在执行的目标方法的参数
    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        // 开始事务
        journal.begin();
        try {
            Object result = method.invoke(target, args == null ? new Object[0] : args);
            // 提交事务
            journal.commit();
            return result;
        } catch (InvocationTargetException e) {
            // 回滚事务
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
