package learning.spring.aop.proxy;

import java.lang.reflect.Proxy;
import java.util.Objects;

/**
 * 基于 JDK {@link Proxy} 为指定接口创建带「伪事务」包装的目标代理。
 */
public final class TransactionProxyFactory {

    private TransactionProxyFactory() {
    }

    /**
     * 为实现了 {@code iface} 的 {@code target} 创建代理实例。
     *
     * @param iface   必须是接口类型，且 {@code target} 应实现该接口
     * @param target  真实对象
     * @param journal 事务日志
     * @param <T>     接口类型
     * @return 代理对象
     */
    public static <T> T create(Class<T> iface, T target, TransactionJournal journal) {
        Objects.requireNonNull(iface, "iface");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(journal, "journal");
        // 判断接口是否是接口
        if (!iface.isInterface()) {
            throw new IllegalArgumentException("iface must be an interface: " + iface.getName());
        }
        // 判断目标对象是否实现了接口
        if (!iface.isInstance(target)) {
            throw new IllegalArgumentException("target must implement " + iface.getName());
        }
        // 获取类加载器
        ClassLoader loader = iface.getClassLoader() != null ? iface.getClassLoader()
                : target.getClass().getClassLoader();
        // 创建代理对象
        return iface.cast(
                Proxy.newProxyInstance(
                        // 类加载器
                        loader,
                        // 创建代理对象的接口
                        new Class<?>[] { iface },
                        // 事务操作工具
                        new TransactionInvocationHandler(target, journal)));
    }
}
