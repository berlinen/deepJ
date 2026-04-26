package learning.spring.ioc;

import learning.spring.ioc.condprops.ShadowBean;
import learning.spring.ioc.condprops.ToggleableBean;
import learning.spring.ioc.core.SimpleApplicationContext;
import learning.spring.ioc.env.Environment;
import learning.spring.ioc.featurehost.FeatureHost;
import learning.spring.ioc.featureimport.ImportedBonus;
import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 模块一任务 4：{@code @ConditionalOnProperty}、{@code Condition}、{@code @EnableFeature}。
 */
class ConditionalAndFeatureTest {

    @Test
    void conditionalOnProperty_skips_bean_when_property_missing_or_mismatched() {
        Properties p = new Properties();
        p.setProperty("app.toggled", "off");
        SimpleApplicationContext ctx = new SimpleApplicationContext("learning.spring.ioc.condprops", p);
        assertThrows(NoSuchElementException.class, () -> ctx.getBean(ToggleableBean.class));
    }

    @Test
    void conditionalOnProperty_registers_bean_when_value_matches() {
        Properties p = new Properties();
        p.setProperty("app.toggled", "on");
        SimpleApplicationContext ctx = new SimpleApplicationContext("learning.spring.ioc.condprops", p);
        assertEquals("toggle-on", ctx.getBean(ToggleableBean.class).marker());
    }

    @Test
    void enableFeature_imports_extra_component_when_condition_matches() {
        Properties off = new Properties();
        SimpleApplicationContext ctxOff = new SimpleApplicationContext("learning.spring.ioc.featurehost", off);
        assertEquals("host", ctxOff.getBean(FeatureHost.class).role());
        assertThrows(NoSuchElementException.class, () -> ctxOff.getBean(ImportedBonus.class));

        Properties on = new Properties();
        on.setProperty("feature.bonus", "true");
        SimpleApplicationContext ctxOn = new SimpleApplicationContext("learning.spring.ioc.featurehost", on);
        assertEquals("bonus", ctxOn.getBean(ImportedBonus.class).bonus());
    }

    @Test
    void environment_empty_helper_behaves_like_null_properties() {
        SimpleApplicationContext ctx = new SimpleApplicationContext("learning.spring.ioc.condprops", Environment.empty());
        assertThrows(NoSuchElementException.class, () -> ctx.getBean(ToggleableBean.class));
    }

    @Test
    void conditional_annotation_skips_bean_when_condition_false() {
        Properties p = new Properties();
        p.setProperty("app.toggled", "on");
        SimpleApplicationContext ctx = new SimpleApplicationContext("learning.spring.ioc.condprops", p);
        assertEquals("toggle-on", ctx.getBean(ToggleableBean.class).marker());
        assertThrows(NoSuchElementException.class, () -> ctx.getBean(ShadowBean.class));
    }
}
