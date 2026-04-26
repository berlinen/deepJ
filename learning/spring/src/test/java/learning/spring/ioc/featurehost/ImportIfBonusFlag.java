package learning.spring.ioc.featurehost;

import learning.spring.ioc.condition.Condition;
import learning.spring.ioc.env.Environment;

/**
 * 当 {@code feature.bonus=true} 时允许 {@link EnableFeature} 导入额外 Bean。
 */
public final class ImportIfBonusFlag implements Condition {

    @Override
    public boolean matches(Environment environment) {
        String v = environment.getProperty("feature.bonus");
        return v != null && "true".equalsIgnoreCase(v.trim());
    }
}
