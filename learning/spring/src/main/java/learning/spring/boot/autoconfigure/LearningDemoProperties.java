package learning.spring.boot.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 教学用配置项，对齐 {@code learning/spring/TARGET.md} 模块三「{@code @ConfigurationProperties}」。
 *
 * <p>在 {@code application.properties} 中使用前缀 {@code learning.demo}，例如：</p>
 * <pre>{@code learning.demo.enabled=true
 * learning.demo.banner-text=hello}</pre>
 */
@ConfigurationProperties(prefix = "learning.demo")
public class LearningDemoProperties {

    /**
     * 是否装配演示 Bean；默认关闭，避免污染任意引入本模块的 Spring Boot 应用。
     */
    private boolean enabled = false;

    /**
     * 演示文案，用于断言配置绑定是否生效。
     */
    private String bannerText = "deepJava-learning";

    /**
     * @return 是否启用演示功能
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * @param enabled 是否启用
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * @return 演示文案
     */
    public String getBannerText() {
        return bannerText;
    }

    /**
     * @param bannerText 演示文案
     */
    public void setBannerText(String bannerText) {
        this.bannerText = bannerText;
    }
}
