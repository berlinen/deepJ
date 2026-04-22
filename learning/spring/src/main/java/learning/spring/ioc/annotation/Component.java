package learning.spring.ioc.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记一个类应被简版 IOC 容器托管。
 *
 * <p>对齐 {@code learning/spring/TARGET.md} 模块一「扫描 @Component」。</p>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Component {

    /**
     * Bean 名称；为空时使用类名首字母小写的默认策略。
     */
    String value() default "";
}

