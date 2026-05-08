package learning.spring.aop.aspect;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记方法返回值可被缓存（教学版：进程内 {@link java.util.concurrent.ConcurrentHashMap}）。
 *
 * <p>缓存键 = {@link #namespace()} + 声明类型全名 + 方法名 + 参数 {@link java.util.Arrays#deepToString(Object[])}。</p>
 */
//
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ApiCacheAble {

    /**
     * 逻辑命名空间，避免不同类同名方法键冲突；空串表示使用 {@code default}。
     *
     * @return 命名空间
     */
    // 作用：给缓存加一个 “分组名”，防止不同方法的缓存键冲突！
    // namespace = 防止缓存键冲突
    String namespace() default "";
}
