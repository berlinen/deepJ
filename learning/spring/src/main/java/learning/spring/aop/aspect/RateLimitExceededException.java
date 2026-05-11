package learning.spring.aop.aspect;

/**
 * 触发 {@link RateLimit} 后仍尝试调用目标方法时抛出。
 */
public final class RateLimitExceededException extends RuntimeException {

    /**
     * @param message 说明信息
     */
    public RateLimitExceededException(String message) {
        super(message);
    }
}
