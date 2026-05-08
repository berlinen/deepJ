package learning.spring.aop.aspect;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;

/**
 * 对 {@link ApiCacheAble} 方法做进程内结果缓存（命中则不再调用目标方法）。
 */
@Aspect // 这是 AOP 切面 作用：拦截方法 → 做缓存
public final class ApiCacheAspect {

    // 缓存表 作用：存储缓存数据
    private final ConcurrentMap<String, Object> store;

    /**
     * 使用默认空存储（新建切面实例即独立一份缓存）。
     */
    public ApiCacheAspect() {
        this.store = new ConcurrentHashMap<>();
    }

    /**
     * @param store 外部注入的缓存表，便于测试共享或预置数据
     */
    public ApiCacheAspect(ConcurrentMap<String, Object> store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    /**
     * 环绕通知：先查缓存，未命中再执行目标方法并写入缓存。
     *
     * @param joinPoint 连接点
     * @return 缓存值或目标方法返回值
     * @throws Throwable 目标方法异常
     */
    @Around("execution(* *(..))") // 拦截项目里所有方法（* 表示任意返回值，(..) 表示任意参数） // ProceedingJoinPoint：当前正在执行的目标方法
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        // 检查方法有没有 @ApiCacheAble 注解
        ApiCacheAble marker = resolveApiCacheAble(joinPoint);
        if (marker == null) {
            return joinPoint.proceed(); // 没注解 → 不缓存，直接执行
        }
        //  如果方法返回 void，不缓存
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        if (signature.getReturnType() == void.class) {
            return joinPoint.proceed(); // 返回 void，不缓存，直接执行
        }
        // 生成缓存 key（唯一不重复）
        // key 长成这样：namespace|类名#方法名|[参数1,参数2]
        String key = buildKey(marker, signature, joinPoint.getArgs());
        Object cached = store.get(key);
        if (cached != null) {
            return cached;  // 缓存命中 → 直接返回，不执行目标方法！
        }
        Object result = joinPoint.proceed();
        if (result != null) {
            store.put(key, result);
        }
        return result;
    }

    // 生成缓存 key（唯一不重复）
    private static String buildKey(ApiCacheAble marker, MethodSignature signature, Object[] args) {
        // 获取命名空间
        String ns = marker.namespace().isBlank() ? "default" : marker.namespace();
        // 获取类名
        String typeName = signature.getDeclaringType().getName();
        // 获取方法名
        String method = signature.getName();
        // 返回缓存 key
        return ns + "|" + typeName + "#" + method + "|" + Arrays.deepToString(args);
    }

    // 检查方法有没有 @ApiCacheAble 注解
    private static ApiCacheAble resolveApiCacheAble(ProceedingJoinPoint joinPoint) {
        // 获取方法签名
        Signature signature = joinPoint.getSignature();
        // 判断方法签名是不是 MethodSignature
        if (!(signature instanceof MethodSignature methodSignature)) {
            return null;
        }
        // 判断方法有没有 @ApiCacheAble 注解
        Method ifaceMethod = methodSignature.getMethod();
        // 判断方法有没有 @ApiCacheAble 注解
        if (ifaceMethod.isAnnotationPresent(ApiCacheAble.class)) {
            // 返回注解
            return ifaceMethod.getAnnotation(ApiCacheAble.class);
        }
        Method targetMethod = resolveTargetMethod(joinPoint, methodSignature);
        // 判断目标方法有没有 @ApiCacheAble 注解
        if (targetMethod != null && targetMethod.isAnnotationPresent(ApiCacheAble.class)) {
            return targetMethod.getAnnotation(ApiCacheAble.class);
        }
        return null;
    }

    // 获取目标方法
    private static Method resolveTargetMethod(ProceedingJoinPoint joinPoint, MethodSignature signature) {
        try {
            // 获取目标方法
            return joinPoint.getTarget()
                    .getClass()
                    .getMethod(signature.getName(), signature.getParameterTypes());
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
}
