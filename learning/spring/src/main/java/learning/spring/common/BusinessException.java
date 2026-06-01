package learning.spring.common;

import lombok.Getter;

/**
 * 业务异常 — 带错误码的可预期业务异常
 *
 * <h3>学习要点</h3>
 * <p><b>为什么单独定义 BusinessException？</b><br>
 * <ul>
 *   <li>与系统异常（NullPointerException、SQLException）区分，业务异常是可预期的</li>
 *   <li>携带 code 字段，配合 ErrorCode 枚举，前端可根据 code 做特殊处理</li>
 *   <li>GlobalExceptionHandler 捕获后只打 WARN 日志，不打印堆栈</li>
 * </ul>
 *
 * <p><b>为什么继承 RuntimeException 而不是 Exception？</b><br>
 * RuntimeException 是非检查异常，不需要在方法签名里写 throws。
 * 如果继承 Exception，每个 Service 方法都要写 {@code throws BusinessException}，代码啰嗦。</p>
 *
 * <p><b>使用示例</b><br>
 * {@code throw new BusinessException(ErrorCode.USER_NOT_FOUND);}<br>
 * 或：{@code throw new BusinessException(1099, "自定义错误");}</p>
 *
 * @author deepJava 学习练习
 */
@Getter
public class BusinessException extends RuntimeException {

    /** 业务错误码，配合 ErrorCode 枚举使用 */
    private final int code;

    /**
     * 构造器一：手动传 code + message（灵活但易出错）
     *
     * @param code    错误码
     * @param message 错误描述
     */
    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 构造器二：传 ErrorCode 枚举（推荐，类型安全）
     *
     * @param errorCode 错误码枚举
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }
}
