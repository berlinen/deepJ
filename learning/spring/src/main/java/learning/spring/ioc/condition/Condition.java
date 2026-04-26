package learning.spring.ioc.condition;

import learning.spring.ioc.env.Environment;

/**
 * 条件判断接口（教学版），类似 Spring {@code org.springframework.context.annotation.Condition}。
 *
 * <p>实现类必须提供无参构造器，供容器反射实例化。</p>
 */
@FunctionalInterface
public interface Condition {

    /**
     * @param environment 当前环境（通常来自 {@code application.properties} 或测试注入的 {@link java.util.Properties}）
     * @return 为 {@code true} 时通过条件，允许注册对应 Bean / 启用 {@code @EnableFeature} 的导入
     */
    boolean matches(Environment environment);
}
