package learning.spring.log.aspect;

import learning.spring.log.annotation.LogRecord;
import learning.spring.log.core.LogRecorder;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;

import java.lang.reflect.Method;

@Aspect
public class LogRecordAspect {

    private final LogRecorder logRecorder;

    public LogRecordAspect(learning.spring.log.core.LogRecorder logRecorder) {
        this.logRecorder = logRecorder;
    }

    @Around("@annotation(learning.spring.log.annotation.LogRecord)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        LogRecord logRecord = method.getAnnotation(learning.spring.log.annotation.LogRecord.class);

        long start = System.currentTimeMillis();
        Object result = null;
        try {
            result = joinPoint.proceed();
        } finally {
            long cost = System.currentTimeMillis() - start;
            String methodName = signature.getDeclaringType().getSimpleName() + "#" + signature.getName();
            logRecorder.record(logRecord.value(), methodName, joinPoint.getArgs(), result, cost);
        }
        return result;
    }
}
