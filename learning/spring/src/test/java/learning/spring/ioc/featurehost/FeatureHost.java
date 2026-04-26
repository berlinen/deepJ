package learning.spring.ioc.featurehost;

import learning.spring.ioc.annotation.Component;
import learning.spring.ioc.annotation.EnableFeature;
import learning.spring.ioc.featureimport.ImportedBonus;

/**
 * 宿主 Bean：自身随包扫描注册；在满足条件时通过 {@link EnableFeature} 拉入 {@link ImportedBonus}。
 */
@Component
@EnableFeature(value = {ImportedBonus.class}, condition = ImportIfBonusFlag.class)
public final class FeatureHost {

    public String role() {
        return "host";
    }
}
