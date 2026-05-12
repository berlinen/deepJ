package learning.spring.boot.autoconfigure;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * 最小自动配置类：条件装配 + 配置绑定。
 *
 * <p>由 Boot 3.x 的 {@code META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports} 注册。</p>
 */
@AutoConfiguration
@ConditionalOnProperty(prefix = "learning.demo", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(LearningDemoProperties.class)
public class LearningDemoAutoConfiguration {

    /**
     * @param properties 已绑定的 {@link LearningDemoProperties}
     * @return 演示功能 Bean
     */
    @Bean
    public LearningDemoFeature learningDemoFeature(LearningDemoProperties properties) {
        return new LearningDemoFeature(properties.getBannerText());
    }
}
