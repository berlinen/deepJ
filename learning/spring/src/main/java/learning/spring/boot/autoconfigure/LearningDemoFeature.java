package learning.spring.boot.autoconfigure;

/**
 * 由 {@link LearningDemoAutoConfiguration} 在条件满足时注册的演示 Bean。
 */
public final class LearningDemoFeature {

    private final String bannerText;

    /**
     * @param bannerText 来自 {@link LearningDemoProperties} 的绑定值
     */
    public LearningDemoFeature(String bannerText) {
        this.bannerText = bannerText;
    }

    /**
     * @return 已绑定的展示文案
     */
    public String bannerText() {
        return bannerText;
    }
}
