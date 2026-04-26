package learning.spring.ioc.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 当环境中指定 key 的值等于 {@link #havingValue()} 时才注册该 {@link Component}（教学版 {@code @ConditionalOnProperty}）。
 *
 * <p>对齐 {@code learning/spring/TARGET.md} 模块一任务 4。</p>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ConditionalOnProperty {

    /**
     * 配置项名称（如 {@code feature.xxx}）。
     */
    String name();

    /**
     * 期望的值；与 {@link learning.spring.ioc.env.Environment#getProperty(String)} 返回值用 {@link String#equals(Object)} 比较（可先 trim）。
     */
    String havingValue();

    /**
     * 当配置项不存在时是否视为匹配（默认 {@code false}）。
     */
    boolean matchIfMissing() default false;
}
