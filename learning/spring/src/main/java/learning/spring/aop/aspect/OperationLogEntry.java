package learning.spring.aop.aspect;

import java.time.Instant;
import java.util.List;

/**
 * 操作日志记录实体。
 *
 * @param operator   操作人
 * @param timestamp  操作时间
 * @param method     方法签名（接口名.方法名）
 * @param arguments  方法入参快照
 * @param returnValue 返回值快照
 */
public record OperationLogEntry(
        String operator,
        Instant timestamp,
        String method,
        List<Object> arguments,
        Object returnValue) {}
