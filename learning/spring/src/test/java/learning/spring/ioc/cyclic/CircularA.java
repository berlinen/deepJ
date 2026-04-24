package learning.spring.ioc.cyclic;

import learning.spring.ioc.annotation.Autowired;
import learning.spring.ioc.annotation.Component;

/**
 * 与 {@link CircularB} 形成字段级循环依赖，用于练习「提前暴露单例」打破环。
 */
@Component
public final class CircularA {

    @Autowired
    private CircularB circularB;

    public String name() {
        return "A";
    }

    public String viaB() {
        return circularB.backToA();
    }

    public CircularB getCircularB() {
        return circularB;
    }
}
