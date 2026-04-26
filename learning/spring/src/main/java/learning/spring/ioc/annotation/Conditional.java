package learning.spring.ioc.annotation;

import learning.spring.ioc.condition.Condition;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 通用条件：由自定义 {@link Condition} 决定是否注册该 {@link Component}。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Conditional {

    /**
     * 条件实现类（必须有无参构造器）。
     */
    Class<? extends Condition> value();
}
