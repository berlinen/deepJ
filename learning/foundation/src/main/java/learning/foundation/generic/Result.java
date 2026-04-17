package learning.foundation.generic;

import java.util.Objects;

/**
 * 泛型响应封装（学习用）。
 *
 * <p>设计目标：</p>
 * <ul>
 *   <li>不可变：所有字段 `final`。</li>
 *   <li>类型安全：数据由泛型 T 表达。</li>
 * </ul>
 *
 * @param <T> 响应数据类型
 */
public final class Result<T> {
    private final int code;
    private final String message;
    private final T data;

    private Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /**
     * 成功响应。
     *
     * @param data 业务数据（允许为 null）
     * @param <T> 数据类型
     * @return Result
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(0, "success", data);
    }

    /**
     * 失败响应。
     *
     * @param code 错误码（建议非 0）
     * @param message 错误信息（不能为空/不能是空白）
     * @param <T> 数据类型
     * @return Result（data 为 null）
     */
    public static <T> Result<T> fail(int code, String message) {
        if (code == 0) throw new IllegalArgumentException("code must not be 0 for fail");
        Objects.requireNonNull(message, "message must not be null");
        if (message.isBlank()) throw new IllegalArgumentException("message must not be blank");
        return new Result<>(code, message, null);
    }

    /**
     * @return 状态码
     */
    public int getCode() {
        return code;
    }

    /**
     * @return 提示信息
     */
    public String getMessage() {
        return message;
    }

    /**
     * @return 响应数据
     */
    public T getData() {
        return data;
    }
}

