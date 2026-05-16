package learning.spring.mvc.common;

/**
 * 可预期的业务异常，例如用户不存在、状态不允许变更等。
 */
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int code() {
        return code;
    }
}
