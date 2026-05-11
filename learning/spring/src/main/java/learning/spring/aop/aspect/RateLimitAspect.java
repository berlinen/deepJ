package learning.spring.aop.aspect;

import java.lang.reflect.Method;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;

/**
 * 对 {@link RateLimit} 标注的方法做滑动窗口限流。
 */
@Aspect
public final class RateLimitAspect {

    private final InMemorySlidingWindowLimiter limiter;

    /**
     * 使用 UTC 系统时钟与独立内存计数器。
     */
    public RateLimitAspect() {
        this.limiter = new InMemorySlidingWindowLimiter(Clock.systemUTC());
    }

    /**
     * @param limiter 外部注入的限流器，便于测试
     */
    public RateLimitAspect(InMemorySlidingWindowLimiter limiter) {
        this.limiter = Objects.requireNonNull(limiter, "limiter");
    }

    /**
     * 环绕通知：限流通过后再执行目标方法。
     *
     * @param joinPoint 连接点
     * @return 目标方法返回值
     * @throws Throwable           目标方法异常
     * @throws RateLimitExceededException 超过配额
     */
    @Around("execution(* *(..))")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        // 获取限流注解
        RateLimit marker = resolveRateLimit(joinPoint);
        // 如果限流注解为空，直接执行目标方法
        if (marker == null) {
            // 执行目标方法
            return joinPoint.proceed();
        }
        // 获取方法签名
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        // 获取窗口时间
        Duration window = Duration.of(marker.window(), toChronoUnit(marker.windowUnit()));
        // 生成限流 key
        String key = buildKey(marker, signature, joinPoint.getArgs());
        // 尝试获取限流
        if (!limiter.tryAcquire(key, marker.maxRequests(), window)) {
            // 超过配额，抛出异常
            throw new RateLimitExceededException(
                    "rate limit exceeded: key=" + key + ", max=" + marker.maxRequests() + ", window=" + window);
        }
        // 执行目标方法
        return joinPoint.proceed();
    }

    // 生成限流 key
    private static String buildKey(RateLimit marker, MethodSignature signature, Object[] args) {
        // 获取命名空间
        String ns = marker.namespace().isBlank() ? "default" : marker.namespace();
        // 获取类名
        String typeName = signature.getDeclaringType().getName();
        // 获取方法名
        String method = signature.getName();
        // 返回限流 key
        return ns + "|" + typeName + "#" + method + "|" + Arrays.deepToString(args);
    }

    private static RateLimit resolveRateLimit(ProceedingJoinPoint joinPoint) {
        // 获取方法签名
        Signature signature = joinPoint.getSignature();
        // 判断方法签名是不是 MethodSignature
        if (!(signature instanceof MethodSignature methodSignature)) {
            // 如果不是，返回 null
            return null;
        }
        // 获取方法
        Method ifaceMethod = methodSignature.getMethod();
        // 判断方法有没有 @RateLimit 注解
        if (ifaceMethod.isAnnotationPresent(RateLimit.class)) {
            // 有注解，返回注解
            return ifaceMethod.getAnnotation(RateLimit.class);
        }
        // 获取目标方法
        Method targetMethod = resolveTargetMethod(joinPoint, methodSignature);
        // 判断目标方法有没有 @RateLimit 注解
        if (targetMethod != null && targetMethod.isAnnotationPresent(RateLimit.class)) {
            return targetMethod.getAnnotation(RateLimit.class);
        }
        return null;
    }

    private static Method resolveTargetMethod(ProceedingJoinPoint joinPoint, MethodSignature signature) {
        try {
            // 获取目标方法
            return joinPoint.getTarget()
                    .getClass()
                    // 获取目标方法名
                    .getMethod(signature.getName(), signature.getParameterTypes());
        } catch (NoSuchMethodException e) {
            // 如果方法不存在，返回 null
            return null;
        }
    }

    // 将 TimeUnit 转换为 ChronoUnit
    private static java.time.temporal.ChronoUnit toChronoUnit(TimeUnit unit) {
        return switch (unit) {
            case NANOSECONDS -> java.time.temporal.ChronoUnit.NANOS;
            case MICROSECONDS -> java.time.temporal.ChronoUnit.MICROS;
            case MILLISECONDS -> java.time.temporal.ChronoUnit.MILLIS;
            case SECONDS -> java.time.temporal.ChronoUnit.SECONDS;
            case MINUTES -> java.time.temporal.ChronoUnit.MINUTES;
            case HOURS -> java.time.temporal.ChronoUnit.HOURS;
            case DAYS -> java.time.temporal.ChronoUnit.DAYS;
        };
    }
}
