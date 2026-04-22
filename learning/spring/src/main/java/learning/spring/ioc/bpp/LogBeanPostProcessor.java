package learning.spring.ioc.bpp;

import learning.spring.ioc.annotation.Loggable;
import learning.spring.ioc.core.BeanPostProcessor;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Objects;

/**
 * 对 {@link Loggable} Bean 返回 JDK 动态代理，在方法调用前后打印日志。
 *
 * <p>对齐 {@code learning/spring/TARGET.md} 模块一任务 2（BPP 返回代理对象）。</p>
 */
public final class LogBeanPostProcessor implements BeanPostProcessor {

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        Objects.requireNonNull(bean, "bean");
        if (!bean.getClass().isAnnotationPresent(Loggable.class)) {
            return bean;
        }
        Class<?>[] interfaces = bean.getClass().getInterfaces();
        if (interfaces.length == 0) {
            // 教学版：只做 JDK 代理（需接口）。无接口的场景留给后续 AOP/CGLIB 学习。
            return bean;
        }
        InvocationHandler handler = new LoggingInvocationHandler(bean, beanName);
        return Proxy.newProxyInstance(bean.getClass().getClassLoader(), interfaces, handler);
    }

    private static final class LoggingInvocationHandler implements InvocationHandler {

        private final Object target;
        private final String beanName;

        private LoggingInvocationHandler(Object target, String beanName) {
            this.target = target;
            this.beanName = beanName;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String arguments = args == null ? "" : Arrays.toString(args);
            System.out.println("[LOG] bean=" + beanName + " method=" + method.getName() + " args=" + arguments);
            try {
                Object result = method.invoke(target, args);
                System.out.println("[LOG] bean=" + beanName + " method=" + method.getName() + " result=" + result);
                return result;
            } catch (Throwable e) {
                System.out.println("[LOG] bean=" + beanName + " method=" + method.getName() + " ex=" + e.getClass().getName());
                throw e;
            }
        }
    }
}

