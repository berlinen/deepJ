package learning.spring.ioc.core;

import learning.spring.ioc.annotation.Autowired;
import learning.spring.ioc.annotation.Component;
import learning.spring.ioc.annotation.Conditional;
import learning.spring.ioc.annotation.ConditionalOnProperty;
import learning.spring.ioc.annotation.EnableFeature;
import learning.spring.ioc.condition.Condition;
import learning.spring.ioc.env.Environment;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.*;

/**
 * 手写简版 IOC 容器（对齐 {@code learning/spring/TARGET.md} 模块一任务 1 / 任务 3）。
 *
 * <p>能力范围（教学最小闭环）：</p>
 *
 * <ul>
 *   <li>扫描指定包下的 {@link Component}</li>
 *   <li>无参构造实例化、单例缓存</li>
 *   <li>{@link Autowired} 字段注入（按类型）</li>
 *   <li>单例 <strong>字段循环依赖</strong>：通过「创建中 + 提前暴露」打破环（类比其他框架的三级缓存动机）</li>
 *   <li>支持 {@link #getBean(String)} 与 {@link #getBean(Class)}</li>
 *   <li>支持注册 {@link BeanPostProcessor}（初始化后增强/返回代理）</li>
 *   <li>条件注册：{@link ConditionalOnProperty}、{@link Conditional}、{@link EnableFeature}（教学版）</li>
 * </ul>
 *
 * <p>约束：</p>
 *
 * <ul>
 *   <li>仅支持 classpath 为文件系统目录的扫描（适合本仓库学习代码）；不处理嵌套 jar。</li>
 *   <li>不实现真实 Spring 的完整三级缓存/生命周期回调/构造器循环依赖等。</li>
 * </ul>
 */
public final class SimpleApplicationContext {

    private final Environment environment;

    /** 组件名 → 类 */
    private final Map<String, Class<?>> componentTypes = new LinkedHashMap<>();

    /** 一级：成品单例（属性已注入、已跑过 BPP） */
    private final Map<String, Object> singletonObjects = new HashMap<>();

    /** 二级：提前暴露的「未完全初始化」单例，用于解决字段循环依赖 */
    private final Map<String, Object> earlySingletonObjects = new HashMap<>();

    private final Set<String> singletonsCurrentlyInCreation = new HashSet<>();

    private final List<BeanPostProcessor> postProcessors = new ArrayList<>();

    /**
     * 创建容器：扫描包并<strong>全量预创建</strong>已注册的 @Component 单例（先注册后实例化，便于教学/断点；每个 Bean
     * 的实例化与注入路径仍是「按需 getSingleton」，从而支持字段循环依赖）。
     *
     * <p>环境：尝试从 classpath 加载 {@code application.properties}（不存在则等价于空配置）。</p>
     *
     * @param basePackage 扫描根包
     */
    public SimpleApplicationContext(String basePackage) {
        this(basePackage, Environment.fromClasspath("application.properties"));
    }

    /**
     * 使用给定 {@link Properties} 构造环境（测试与演示常用）。
     *
     * @param basePackage 扫描根包
     * @param properties  配置项；可为 {@code null} 表示空环境
     */
    public SimpleApplicationContext(String basePackage, Properties properties) {
        this(basePackage, new Environment(properties));
    }

    /**
     * @param basePackage 扫描根包
     * @param environment 条件注解与 {@link Condition} 的判断来源
     */
    public SimpleApplicationContext(String basePackage, Environment environment) {
        Objects.requireNonNull(basePackage, "basePackage");
        this.environment = Objects.requireNonNull(environment, "environment");
        registerComponents(basePackage);
        for (String beanName : new ArrayList<>(componentTypes.keySet())) {
            doGetBean(beanName);
        }
    }

    /**
     * 注册 BeanPostProcessor，并对<strong>已创建</strong>的成品 Bean 再跑一遍后处理（教学版，便于在测试中追加代理）。
     */
    public void addPostProcessor(BeanPostProcessor processor) {
        postProcessors.add(Objects.requireNonNull(processor, "processor"));
        applyPostProcessors();
    }

    public Object getBean(String name) {
        Objects.requireNonNull(name, "name");
        return doGetBean(name);
    }

    @SuppressWarnings("unchecked")
    public <T> T getBean(Class<T> type) {
        Objects.requireNonNull(type, "type");
        List<Object> candidates = new ArrayList<>();
        for (Object bean : singletonObjects.values()) {
            if (type.isAssignableFrom(proxyAgreedClass(bean))) {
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

    private Object doGetBean(String name) {
        Object finished = singletonObjects.get(name);
        if (finished != null) {
            return finished;
        }
        Class<?> type = componentTypes.get(name);
        if (type == null) {
            throw new NoSuchElementException("No bean named '" + name + "'");
        }
        return getSingleton(name, type);
    }

    /**
     * 单例获取：在属性注入前把裸实例放入 earlySingletonObjects，使嵌套 getBean 能拿到“半成品”并打断循环。
     */
    private Object getSingleton(String beanName, Class<?> type) {
        Object early = earlySingletonObjects.get(beanName);
        if (early != null) {
            return early;
        }
        if (singletonsCurrentlyInCreation.contains(beanName)) {
            if (earlySingletonObjects.containsKey(beanName)) {
                return earlySingletonObjects.get(beanName);
            }
            throw new IllegalStateException("Circular construction not supported (constructor cycle?): " + beanName);
        }
        singletonsCurrentlyInCreation.add(beanName);
        try {
            Object raw = newInstance(type);
            earlySingletonObjects.put(beanName, raw);
            injectFields(raw, beanName);
            Object afterBpp = applyPostProcessorsForBean(raw, beanName);
            earlySingletonObjects.remove(beanName);
            singletonObjects.put(beanName, afterBpp);
            return afterBpp;
        } finally {
            singletonsCurrentlyInCreation.remove(beanName);
        }
    }

    private void registerComponents(String basePackage) {
        List<Class<?>> scanned = scanClasses(basePackage);
        for (Class<?> clazz : scanned) {
            tryRegisterComponent(clazz);
        }
        expandEnableFeatureImports();
    }

    /**
     * 对已注册的宿主 Bean 处理 {@link EnableFeature}：条件成立时导入更多 {@link Component}（可链式触发多轮）。
     */
    private void expandEnableFeatureImports() {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Class<?> host : new LinkedHashSet<>(componentTypes.values())) {
                EnableFeature ef = host.getAnnotation(EnableFeature.class);
                if (ef == null) {
                    continue;
                }
                if (!newCondition(ef.condition()).matches(environment)) {
                    continue;
                }
                for (Class<?> imported : ef.value()) {
                    if (tryRegisterComponent(imported)) {
                        changed = true;
                    }
                }
            }
        }
    }

    /**
     * @return {@code true} 表示新注册了一个组件定义
     */
    private boolean tryRegisterComponent(Class<?> clazz) {
        if (!clazz.isAnnotationPresent(Component.class)) {
            return false;
        }
        if (!matchesConditionalOnProperty(clazz)) {
            return false;
        }
        if (!matchesConditional(clazz)) {
            return false;
        }
        Component comp = clazz.getAnnotation(Component.class);
        String beanName = deriveBeanName(clazz, comp.value());
        if (componentTypes.containsKey(beanName)) {
            if (componentTypes.get(beanName) == clazz) {
                return false;
            }
            throw new IllegalStateException("Duplicate bean name '" + beanName + "' for " + clazz.getName());
        }
        componentTypes.put(beanName, clazz);
        return true;
    }

    private boolean matchesConditionalOnProperty(Class<?> clazz) {
        ConditionalOnProperty ann = clazz.getAnnotation(ConditionalOnProperty.class);
        if (ann == null) {
            return true;
        }
        String key = ann.name();
        String expected = ann.havingValue();
        String actual = environment.getProperty(key);
        if (actual == null) {
            return ann.matchIfMissing();
        }
        return expected.equals(actual.trim());
    }

    private boolean matchesConditional(Class<?> clazz) {
        Conditional c = clazz.getAnnotation(Conditional.class);
        if (c == null) {
            return true;
        }
        return newCondition(c.value()).matches(environment);
    }

    private static Condition newCondition(Class<? extends Condition> type) {
        try {
            Constructor<? extends Condition> ctor = type.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Condition must declare a no-arg constructor: " + type.getName(), e);
        }
    }

    private void injectFields(Object bean, String forBeanName) {
        for (Field field : bean.getClass().getDeclaredFields()) {
            if (!field.isAnnotationPresent(Autowired.class)) {
                continue;
            }
            field.setAccessible(true);
            Object dependency;
            if (isSelfAutowired(field, bean, forBeanName)) {
                dependency = doGetBean(forBeanName);
            } else {
                Class<?> depType = field.getType();
                String depName = findUniqueBeanNameForType(depType, field, forBeanName);
                dependency = doGetBean(depName);
            }
            setField(bean, field, dependency);
        }
    }

    private String findUniqueBeanNameForType(Class<?> depType, Field field, String requestingName) {
        List<String> names = new ArrayList<>();
        for (Map.Entry<String, Class<?>> e : componentTypes.entrySet()) {
            if (e.getKey().equals(requestingName)) {
                continue;
            }
            if (depType.isAssignableFrom(e.getValue())) {
                names.add(e.getKey());
            }
        }
        if (names.isEmpty()) {
            throw new IllegalStateException("No @Component for type " + depType.getName() + " required by " + requestingName
                    + "." + field.getName());
        }
        if (names.size() > 1) {
            throw new IllegalStateException("Multiple @Component for type " + depType.getName() + " required by " + requestingName
                    + "." + field.getName() + " candidates " + names);
        }
        return names.get(0);
    }

    private static boolean isSelfAutowired(Field field, Object bean, String forBeanName) {
        if (!field.getType().isAssignableFrom(bean.getClass())) {
            return false;
        }
        String expected = findBeanNameForType(bean.getClass());
        return expected != null && expected.equals(forBeanName);
    }

    private static String findBeanNameForType(Class<?> type) {
        if (!type.isAnnotationPresent(Component.class)) {
            return null;
        }
        Component c = type.getAnnotation(Component.class);
        return deriveBeanName(type, c.value());
    }

    private Object applyPostProcessorsForBean(Object bean, String beanName) {
        Object current = bean;
        for (BeanPostProcessor pp : postProcessors) {
            current = Objects.requireNonNull(
                    pp.postProcessAfterInitialization(current, beanName), "post processor returned null");
        }
        return current;
    }

    private void applyPostProcessors() {
        if (postProcessors.isEmpty() || singletonObjects.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Object> entry : List.copyOf(singletonObjects.entrySet())) {
            String name = entry.getKey();
            Object original = entry.getValue();
            Object after = applyPostProcessorsForBean(original, name);
            if (after != original) {
                singletonObjects.put(name, after);
            }
        }
    }

    private static Class<?> proxyAgreedClass(Object bean) {
        if (bean == null) {
            return Object.class;
        }
        if (isJdkProxy(bean)) {
            return bean.getClass().getInterfaces().length == 0 ? bean.getClass() : bean.getClass().getInterfaces()[0];
        }
        return bean.getClass();
    }

    private static boolean isJdkProxy(Object bean) {
        return java.lang.reflect.Proxy.isProxyClass(bean.getClass());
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
