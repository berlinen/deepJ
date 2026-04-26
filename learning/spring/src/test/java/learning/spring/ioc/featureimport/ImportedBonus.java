package learning.spring.ioc.featureimport;

import learning.spring.ioc.annotation.Component;

/**
 * 位于与 {@code featurehost} 不同的包，默认包扫描扫不到；由 {@link learning.spring.ioc.featurehost.FeatureHost}
 * 上的 {@link learning.spring.ioc.annotation.EnableFeature} 按需导入。
 */
@Component
public final class ImportedBonus {

    public String bonus() {
        return "bonus";
    }
}
