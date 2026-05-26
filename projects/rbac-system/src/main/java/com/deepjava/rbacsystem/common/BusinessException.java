package com.deepjava.rbacsystem.common;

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
 * 使用示例：{@code throw new BusinessException(ErrorCode.USER_NOT_FOUND);}<br>
 * 或：{@code throw new BusinessException(1099, "自定义错误");}</p>
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }
}
