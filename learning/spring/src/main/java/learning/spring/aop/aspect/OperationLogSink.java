package learning.spring.aop.aspect;

/**
 * 操作日志持久化抽象。
 */
@FunctionalInterface
public interface OperationLogSink {

    /**
     * 保存一条操作日志。
     *
     * @param entry 待保存日志
     */
    void save(OperationLogEntry entry);
}
