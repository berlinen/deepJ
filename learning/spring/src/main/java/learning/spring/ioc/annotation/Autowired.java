package learning.spring.ioc.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记字段需要由容器注入。
 *
 * <p>教学版约束：仅支持字段注入；实际生产推荐构造器注入。</p>
 */
@Target(ElementType.FIELD) // 标记这个注解可以用于字段
@Retention(RetentionPolicy.RUNTIME) // 标记这个注解在运行时生效 Spring 可以用反射读到它。
public @interface Autowired {} // 定义一个注解名字叫 Autowired。

