package learning.spring.ioc.core;

/**
 * 简化版 BeanPostProcessor：仅保留初始化后的增强点，用于返回代理对象。
 */
public interface BeanPostProcessor {

    /**
     * 在 Bean 初始化完成后调用。实现可返回原对象或包装后的代理对象。
     *
     * @param bean 原始 Bean
     * @param beanName Bean 名称
     * @return 可能被包装后的 Bean
     */
    Object postProcessAfterInitialization(Object bean, String beanName);
}

