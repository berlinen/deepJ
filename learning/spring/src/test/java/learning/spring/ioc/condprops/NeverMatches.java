package learning.spring.ioc.condprops;

import learning.spring.ioc.condition.Condition;
import learning.spring.ioc.env.Environment;

/** 永远不匹配，用于断言 {@link learning.spring.ioc.annotation.Conditional} 生效。 */
public final class NeverMatches implements Condition {

    @Override
    public boolean matches(Environment environment) {
        return false;
    }
}
