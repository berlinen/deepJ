package learning.spring.ioc.env;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import java.util.Properties;

/**
 * 简版运行环境：封装 {@link Properties}，供 {@link learning.spring.ioc.condition.Condition} 与条件注解判断使用。
 *
 * <p>对齐 {@code learning/spring/TARGET.md} 模块一任务 4（读取 application.properties）。</p>
 */
public final class Environment {

    private final Properties properties;

    /**
     * @param properties 可为 {@code null}，视为空环境
     */
    public Environment(Properties properties) {
        this.properties = new Properties();
        if (properties != null) {
            this.properties.putAll(properties);
        }
    }

    /**
     * 从 classpath 加载资源（不存在则视为空配置，不抛错）。
     *
     * @param classpathResource 例如 {@code application.properties}
     */
    public static Environment fromClasspath(String classpathResource) {
        Objects.requireNonNull(classpathResource, "classpathResource");
        Properties p = new Properties();
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        try (InputStream in = cl.getResourceAsStream(classpathResource)) {
            if (in != null) {
                p.load(in);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load classpath resource: " + classpathResource, e);
        }
        return new Environment(p);
    }

    /** 无任何配置项的环境。 */
    public static Environment empty() {
        return new Environment(null);
    }

    /**
     * 读取配置项；不存在时返回 {@code null}。
     *
     * @param key 属性键
     */
    public String getProperty(String key) {
        if (key == null) {
            return null;
        }
        return properties.getProperty(key.trim());
    }
}
