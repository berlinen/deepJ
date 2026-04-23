package learning.spring.ioc.core;

import learning.spring.ioc.annotation.Autowired;
import learning.spring.ioc.annotation.Component;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.*;

/**
 * 手写简版 IOC 容器（对齐 {@code learning/spring/TARGET.md} 模块一任务 1）。
 *
 * <p>能力范围（教学最小闭环）：</p>
 *
 * <ul>
 *   <li>扫描指定包下的 {@link Component}</li>
 *   <li>无参构造实例化并缓存</li>
 *   <li>{@link Autowired} 字段注入（按类型）</li>
 *   <li>支持 {@link #getBean(String)} 与 {@link #getBean(Class)}</li>
 *   <li>支持注册 {@link BeanPostProcessor}（初始化后增强/返回代理）</li>
 * </ul>
 *
 * <p>约束：</p>
 *
 * <ul>
 *   <li>仅支持 classpath 为文件系统目录的扫描（适合本仓库学习代码）；不处理嵌套 jar。</li>
 *   <li>仅支持单例；不实现 Spring 的三级缓存与生命周期回调。</li>
 * </ul>
 */
public final class SimpleApplicationContext {
    // 按名字存 Bean
    private final Map<String, Object> beansByName = new HashMap<>();
    // 按类型存 Bean
    private final Map<Class<?>, Object> beansByType = new HashMap<>();
    // 所有的 Bean 增强器（AOP 用）
    private final List<BeanPostProcessor> postProcessors = new ArrayList<>();

    /**
     * 创建容器并扫描指定 basePackage。
     *
     * @param basePackage 扫描根包（如 {@code learning.spring.ioc.fixtures}）
     */
    public SimpleApplicationContext(String basePackage) {
        Objects.requireNonNull(basePackage, "basePackage");
        scanAndInstantiate(basePackage);
        injectAutowiredFields();
    }

    /**
     * 注册后置处理器（仅用于测试/扩展；真实 Spring 会在扫描阶段把 BPP 也当作 bean）。
     *
     * @param processor 后置处理器
     */
    public void addPostProcessor(BeanPostProcessor processor) {
        postProcessors.add(Objects.requireNonNull(processor, "processor"));
        // 教学版：运行时注册 post processor 后，立即对现有 bean 应用一次增强。
        applyPostProcessors();
    }

    /**
     * 根据 beanName 取 Bean。
     *
     * @param name bean 名
     * @return bean 实例
     */
    public Object getBean(String name) {
        Objects.requireNonNull(name, "name");
        Object bean = beansByName.get(name);
        if (bean == null) {
            throw new NoSuchElementException("No bean named '" + name + "'");
        }
        return bean;
    }

    /**
     * 根据类型取 Bean（支持实现类/接口：按 assignable 匹配）。
     *
     * @param type bean 类型
     * @return bean 实例
     * @param <T> 类型
     */
    @SuppressWarnings("unchecked")
    public <T> T getBean(Class<T> type) {
        Objects.requireNonNull(type, "type");
        Object exact = beansByType.get(type);
        if (exact != null) {
            return (T) exact;
        }
        List<Object> candidates = new ArrayList<>();
        for (Object bean : beansByName.values()) {
            if (type.isAssignableFrom(bean.getClass())) {
                candidates.add(bean);
            }
        }
        if (candidates.isEmpty()) {
            throw new NoSuchElementException("No bean of type " + type.getName());
        }
        if (candidates.size() > 1) {
            throw new IllegalStateException("Multiple beans of type " + type.getName() + ": " + candidates);
        }
        return (T) candidates.get(0);
    }

    private void scanAndInstantiate(String basePackage) {
        for (Class<?> clazz : scanClasses(basePackage)) {
            Component component = clazz.getAnnotation(Component.class);
            if (component == null) {
                continue;
            }
            String beanName = deriveBeanName(clazz, component.value());
            Object bean = newInstance(clazz);
            if (beansByName.containsKey(beanName)) {
                throw new IllegalStateException("Duplicate bean name '" + beanName + "' for " + clazz.getName());
            }
            beansByName.put(beanName, bean);
            beansByType.put(clazz, bean);
        }
    }

    private void injectAutowiredFields() {
        for (Object bean : beansByName.values()) {
            for (Field field : bean.getClass().getDeclaredFields()) {
                if (!field.isAnnotationPresent(Autowired.class)) {
                    continue;
                }
                Object dependency = getBean(field.getType());
                setField(bean, field, dependency);
            }
        }
    }

    private void applyPostProcessors() {
        if (postProcessors.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Object> entry : List.copyOf(beansByName.entrySet())) {
            String name = entry.getKey();
            Object bean = entry.getValue();
            Object current = bean;
            for (BeanPostProcessor pp : postProcessors) {
                current = Objects.requireNonNull(pp.postProcessAfterInitialization(current, name), "post processor returned null");
            }
            if (current != bean) {
                beansByName.put(name, current);
                // 同时更新「原类型」与「代理类型」映射，便于按接口/实现类取回。
                beansByType.put(bean.getClass(), current);
                beansByType.put(current.getClass(), current);
            }
        }
    }

    private static String deriveBeanName(Class<?> clazz, String explicitName) {
        if (explicitName != null && !explicitName.isBlank()) {
            return explicitName.trim();
        }
        String simple = clazz.getSimpleName();
        if (simple.isEmpty()) {
            throw new IllegalArgumentException("Anonymous class cannot be a bean: " + clazz);
        }
        return Character.toLowerCase(simple.charAt(0)) + simple.substring(1);
    }

    private static Object newInstance(Class<?> clazz) {
        try {
            Constructor<?> ctor = clazz.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to instantiate " + clazz.getName() + " (need no-arg constructor)", e);
        }
    }

    private static void setField(Object target, Field field, Object value) {
        try {
            field.setAccessible(true);
            field.set(target, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Failed to inject field " + field.getName() + " into " + target.getClass().getName(), e);
        }
    }

    private static List<Class<?>> scanClasses(String basePackage) {
        String path = basePackage.replace('.', '/');
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        try {
            Enumeration<URL> resources = cl.getResources(path);
            List<Class<?>> classes = new ArrayList<>();
            while (resources.hasMoreElements()) {
                URL url = resources.nextElement();
                if ("file".equals(url.getProtocol())) {
                    classes.addAll(scanDirectory(basePackage, new File(url.toURI())));
                    continue;
                }
                if ("jar".equals(url.getProtocol())) {
                    // 可读 jar，但本仓库学习代码主要跑在 classes 目录，避免引入复杂度。
                    JarURLConnection ignored = (JarURLConnection) url.openConnection();
                    throw new UnsupportedOperationException("Jar scanning is not supported in this learning container: " + ignored.getJarFileURL());
                }
                throw new UnsupportedOperationException("Unsupported classpath protocol: " + url);
            }
            return classes;
        } catch (IOException | URISyntaxException e) {
            throw new IllegalStateException("Failed to scan package " + basePackage, e);
        }
    }

    private static List<Class<?>> scanDirectory(String basePackage, File dir) {
        File[] files = dir.listFiles();
        if (files == null) {
            return List.of();
        }
        List<Class<?>> classes = new ArrayList<>();
        for (File file : files) {
            if (file.isDirectory()) {
                classes.addAll(scanDirectory(basePackage + "." + file.getName(), file));
                continue;
            }
            if (!file.getName().endsWith(".class") || file.getName().contains("$")) {
                continue;
            }
            String className = basePackage + "." + file.getName().substring(0, file.getName().length() - ".class".length());
            classes.add(loadClass(className));
        }
        return classes;
    }

    private static Class<?> loadClass(String className) {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Failed to load class: " + className, e);
        }
    }
}

