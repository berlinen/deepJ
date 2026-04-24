package learning.spring.ioc.cyclic;

import learning.spring.ioc.annotation.Autowired;
import learning.spring.ioc.annotation.Component;

/**
 * 与 {@link CircularA} 形成字段级循环依赖。
 */
@Component
public final class CircularB {

    @Autowired
    private CircularA circularA;

    public String name() {
        return "B";
    }

    public String backToA() {
        return "from B -> " + circularA.name();
    }

    public CircularA getCircularA() {
        return circularA;
    }
}
