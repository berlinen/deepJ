package learning.spring.ioc.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记该 Bean 需要被日志代理包装（通过 BeanPostProcessor 返回代理对象）。
 */
@Target(ElementType.TYPE) // 标记这个注解可以用于类
@Retention(RetentionPolicy.RUNTIME) // 标记这个注解在运行时生效 Spring 可以用反射读到它。
public @interface Loggable {} // 定义一个注解名字叫 Loggable。

