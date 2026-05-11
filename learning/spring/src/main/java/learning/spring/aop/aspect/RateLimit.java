package learning.spring.aop.aspect;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.concurrent.TimeUnit;

/**
 * 滑动窗口限流（教学版：进程内 {@link java.util.ArrayDeque} + 每 key 同步）。
 *
 * <p>限流键 = {@link #namespace()} + 声明类型全名 + 方法名 + 参数 {@link java.util.Arrays#deepToString(Object[])}。</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface RateLimit {

    /**
     * 时间窗口内允许的最大调用次数（含当前请求）。
     *
     * @return 最大次数，须为正数
     */
    int maxRequests();

    /**
     * 滑动窗口长度。
     *
     * @return 数值
     */
    long window();

    /**
     * {@link #window()} 的单位，默认秒。
     *
     * @return 时间单位
     */
    TimeUnit windowUnit() default TimeUnit.SECONDS;

    /**
     * 逻辑命名空间，避免不同接口同名方法键冲突。
     *
     * @return 命名空间，空串表示 {@code default}
     */
    String namespace() default "";
}
