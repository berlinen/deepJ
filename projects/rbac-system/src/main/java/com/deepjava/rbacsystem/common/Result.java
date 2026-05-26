package com.deepjava.rbacsystem.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一响应体 — 所有 API 返回此格式
 *
 * <h3>学习要点</h3>
 * <p><b>为什么需要统一响应体？</b><br>
 * 前后端约定：前端统一通过 code 判断请求成功/失败，而不是解析不同的 HTTP 状态码。<br>
 * 好处：接口风格统一、前端处理简单、方便做全局拦截和提示。</p>
 *
 * <p><b>JSON 示例</b><br>
 * 成功：{@code {"code":200, "message":"success", "data":{...}, "timestamp":1716618000000}}<br>
 * 失败：{@code {"code":1001, "message":"用户不存在", "data":null, "timestamp":1716618000000}}</p>
 *
 * <p><b>泛型设计</b><br>
 * {@code Result<T>} 中 T 是 data 的类型。成功时 T 是业务对象，失败时 T 为 null。<br>
 * 静态工厂方法 ok()/fail() 返回统一类型，避免手动 new。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {

    private int code;
    private String message;
    private T data;
    private long timestamp;

    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "success", data, System.currentTimeMillis());
    }

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null, System.currentTimeMillis());
    }

    public static <T> Result<T> fail(ErrorCode errorCode) {
        return fail(errorCode.getCode(), errorCode.getMessage());
    }
}
