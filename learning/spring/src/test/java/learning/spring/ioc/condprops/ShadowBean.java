package learning.spring.ioc.condprops;

import learning.spring.ioc.annotation.Component;
import learning.spring.ioc.annotation.Conditional;

@Component
@Conditional(NeverMatches.class)
public final class ShadowBean {

    public String unreachable() {
        return "shadow";
    }
}
