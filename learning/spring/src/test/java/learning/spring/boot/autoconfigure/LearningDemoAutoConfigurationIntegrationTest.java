package learning.spring.boot.autoconfigure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import learning.spring.boot.testapp.LearningBootTestApplication;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

/**
 * 模块三：Boot 3 自动配置注册与条件装配验证。
 */
class LearningDemoAutoConfigurationIntegrationTest {

    /**
     * {@code learning.demo.enabled=true} 时注册 {@link LearningDemoFeature} 并绑定 {@code banner-text}。
     */
    @Nested
    @SpringBootTest(
            classes = LearningBootTestApplication.class,
            properties = {
                "spring.main.web-application-type=none",
                "learning.demo.enabled=true",
                "learning.demo.banner-text=from-properties"
            })
    class WhenEnabled {

        @Autowired
        private ApplicationContext context;

        @Test
        void registersFeatureWithBoundProperties() {
            assertEquals("from-properties", context.getBean(LearningDemoFeature.class).bannerText());
        }
    }

    /**
     * 显式关闭时不应注册演示 Bean。
     */
    @Nested
    @SpringBootTest(
            classes = LearningBootTestApplication.class,
            properties = {
                "spring.main.web-application-type=none",
                "learning.demo.enabled=false"
            })
    class WhenDisabled {

        @Autowired
        private ApplicationContext context;

        @Test
        void doesNotRegisterFeature() {
            assertThrows(
                    NoSuchBeanDefinitionException.class,
                    () -> context.getBean(LearningDemoFeature.class));
        }
    }

    /**
     * 未配置 {@code enabled} 时默认不装配（与 {@link LearningDemoProperties#isEnabled()} 默认 false 一致）。
     */
    @Nested
    @SpringBootTest(
            classes = LearningBootTestApplication.class,
            properties = {"spring.main.web-application-type=none"})
    class WhenPropertyMissing {

        @Autowired
        private ApplicationContext context;

        @Test
        void doesNotRegisterFeature() {
            assertThrows(
                    NoSuchBeanDefinitionException.class,
                    () -> context.getBean(LearningDemoFeature.class));
        }
    }
}
