package learning.spring.ioc.condprops;

import learning.spring.ioc.annotation.Component;
import learning.spring.ioc.annotation.ConditionalOnProperty;

/**
 * 仅当配置 {@code app.toggled=on} 时才会被容器注册。
 */
@Component
@ConditionalOnProperty(name = "app.toggled", havingValue = "on")
public final class ToggleableBean {

    public String marker() {
        return "toggle-on";
    }
}
