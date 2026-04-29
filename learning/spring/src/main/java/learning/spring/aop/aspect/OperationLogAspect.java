package learning.spring.aop.aspect;

import java.time.Clock;
import java.time.Instant;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;

/**
 * 记录 {@link OperationLog} 方法调用的教学切面。
 */
@Aspect
public final class OperationLogAspect {
    private final OperationLogSink sink; // 日志保存器 最终日志要保存到哪里
    private final CurrentOperatorProvider operatorProvider; // 当前操作人提供者 谁在操作（admin/root/ 用户 id）
    private final Clock clock; // 时钟 操作时间

    /**
     * 使用系统时钟创建切面。
     *
     * @param sink             日志下沉实现
     * @param operatorProvider 当前操作人提供者
     */
    public OperationLogAspect(OperationLogSink sink, CurrentOperatorProvider operatorProvider) {
        this(sink, operatorProvider, Clock.systemUTC());
    }

    /**
     * 使用指定时钟创建切面（便于测试可控时间）。
     *
     * @param sink             日志下沉实现
     * @param operatorProvider 当前操作人提供者
     * @param clock            时钟
     */
    public OperationLogAspect(OperationLogSink sink, CurrentOperatorProvider operatorProvider, Clock clock) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.operatorProvider = Objects.requireNonNull(operatorProvider, "operatorProvider");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * 环绕通知：业务执行成功后记录操作日志。
     *
     * @param joinPoint 连接点
     * @return 原方法返回值
     * @throws Throwable 原方法异常
     */
    @Around("execution(* *(..))") // 拦截项目里所有方法（* 表示任意返回值，(..) 表示任意参数） // ProceedingJoinPoint：当前正在执行的目标方法
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        // 执行目标方法
        Object result = joinPoint.proceed();
        // 判断方法有没有 @OperationLog 注解
        if (!hasOperationLog(joinPoint)) {
            return result;
        }
        // 获取方法入参
        List<Object> args = Arrays.asList(joinPoint.getArgs());
        // 获取类名 + 方法名
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        // 创建操作日志记录实体
        String method = signature.getDeclaringType().getSimpleName() + "." + signature.getName();
        // 创建操作日志记录实体 操作人、操作时间、方法签名、方法入参、返回值
        OperationLogEntry entry = new OperationLogEntry(
                operatorProvider.currentOperator(),
                Instant.now(clock),
                method,
                args,
                result);
        // 保存日志
        sink.save(entry);
        // 返回目标方法的返回值
        return result;
    }

    // 判断方法有没有 @OperationLog 注解
    private boolean hasOperationLog(ProceedingJoinPoint joinPoint) {
        // 获取方法签名
        Signature signature = joinPoint.getSignature();
        // 判断方法签名是不是 MethodSignature
        if (!(signature instanceof MethodSignature methodSignature)) {
            return false;
        }
        // 判断方法有没有 @OperationLog 注解
        Method signatureMethod = methodSignature.getMethod();
        if (signatureMethod.isAnnotationPresent(OperationLog.class)) {
            return true; // 有注解直接返回 true
        }
        // 获取目标方法
        Method targetMethod = resolveTargetMethod(joinPoint, methodSignature);
        return targetMethod != null && targetMethod.isAnnotationPresent(OperationLog.class); // 没有注解，则判断目标方法有没有注解
    }

    // 获取目标方法
    private Method resolveTargetMethod(ProceedingJoinPoint joinPoint, MethodSignature signature) { // 获取目标方法 通过类名 + 方法名
        try {
            return joinPoint.getTarget()
                    .getClass()
                    .getMethod(signature.getName(), signature.getParameterTypes());
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

}
