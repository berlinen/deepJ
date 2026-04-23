package learning.spring.ioc.bpp;

import learning.spring.ioc.annotation.Loggable;
import learning.spring.ioc.core.BeanPostProcessor;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Objects;

public final class Logbean implements BeanPostProcessor {
    @Override
    public Object postProcessAfterInitialization(Object bean, String baseName) {
        Objects.requireNonNull(bean, "");

        if(!bean.getClass().isAnnotationPresent(Loggable.class)) {
            return bean;
        }

        Class<?>[] interfaces = bean.getClass().getInterfaces();
        if(interfaces.length == 0) {
            return  bean;
        }
        InvocationHandler handler = new LoggingInvocationHandler(bean, baseName);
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
                // ========== 【异常增强】抛出异常时打印 ==========
                System.out.println("[LOG] bean=" + beanName + " method=" + method.getName() + " ex=" + e.getClass().getName());
                throw e;
            }
        }
    }
}
