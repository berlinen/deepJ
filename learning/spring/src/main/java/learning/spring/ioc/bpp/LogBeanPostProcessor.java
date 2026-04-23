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
    // 实现 BeanPostProcessor 接口 这个接口是Spring 用来处理 Bean 的

    // --------------------- 1. 核心方法：Bean 初始化后执行 ---------------------
    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        Objects.requireNonNull(bean, "bean");

        // 判断：这个 Bean 有没有 @Loggable 注解？
        if (!bean.getClass().isAnnotationPresent(Loggable.class)) {
            return bean; // 没有 → 不处理，直接返回原对象
        }
        // 获取这个 Bean 实现的所有接口
        Class<?>[] interfaces = bean.getClass().getInterfaces();
        // 如果没有接口 → JDK 动态代理做不了，直接返回原对象
        if (interfaces.length == 0) {
            // 教学版：只做 JDK 代理（需接口）。无接口的场景留给后续 AOP/CGLIB 学习。
            return bean;
        }
        // --------------------- 关键：创建 JDK 动态代理 ---------------------
        InvocationHandler handler = new LoggingInvocationHandler(bean, beanName);
        // 生成代理对象，替换原来的 bean
        return Proxy.newProxyInstance(bean.getClass().getClassLoader(), interfaces, handler);
    }

    // --------------------- 2. 代理的真正逻辑：日志打印 ---------------------
    private static final class LoggingInvocationHandler implements InvocationHandler {

        private final Object target; // 真实对象（UserService、OrderService…）
        private final String beanName; // Bean 名字

         // 构造方法：把真实对象传进来
        private LoggingInvocationHandler(Object target, String beanName) {
            this.target = target;
            this.beanName = beanName;
        }

        // --------------------- 3. 调用任何方法都会走这里 ---------------------
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            // ========== 【前置增强】方法执行前打印日志 ==========
            String arguments = args == null ? "" : Arrays.toString(args);
            System.out.println("[LOG] bean=" + beanName + " method=" + method.getName() + " args=" + arguments);
            try {
                // ========== 执行真实的业务方法（你的代码） ==========
                Object result = method.invoke(target, args);
                // ========== 【后置增强】方法执行成功后打印结果 ==========
                System.out.println("[LOG] bean=" + beanName + " method=" + method.getName() + " result=" + result);
                return result;
            } catch (Throwable e) {
                // ========== 【异常增强】抛出异常时打印 ==========
                System.out.println("[LOG] bean=" + beanName + " method=" + method.getName() + " ex=" + e.getClass().getName());
                throw e;
            }
        }
    }
}

