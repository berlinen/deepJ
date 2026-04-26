package learning.spring.ioc.annotation;

import learning.spring.ioc.condition.Condition;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 当 {@link #condition()} 通过时，将 {@link #value()} 中的类型一并注册为
 * Bean（用于「只扫描宿主包、按需拉入其他包」的教学场景）。
 *
 * <p>
 * 宿主类本身需带 {@link Component}，且已通过条件判断完成注册后，才会处理本注解。
 * </p>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface EnableFeature {

    /**
     * 待导入的 {@link Component} 类型（须带 {@link Component}）。
     */
    Class<?>[] value();

    /**
     * 是否执行导入的条件（必须有无参构造器）。
     */
    Class<? extends Condition> condition();
}
