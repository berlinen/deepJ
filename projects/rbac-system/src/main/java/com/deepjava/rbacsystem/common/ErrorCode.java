package com.deepjava.rbacsystem.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 错误码枚举 — 统一管理业务错误码
 *
 * <h3>学习要点</h3>
 * <p><b>错误码设计规范</b><br>
 * <ul>
 *   <li>200 — 成功</li>
 *   <li>400-499 — 客户端错误（参数错误、未认证、未授权）</li>
 *   <li>500-599 — 服务端错误（内部异常）</li>
 *   <li>1000+ — 业务自定义错误（用户不存在、角色不存在等）</li>
 * </ul>
 * 统一用枚举管理，避免散落在各处的“魔法数字”，新增错误码只需加一行枚举。</p>
 *
 * <p><b>面试追问：为什么不用 HTTP 状态码直接表达业务错误？</b><br>
 * HTTP 状态码是有限的且含义固定，业务错误码可以无限扩展。
 * 比如 1001=用户不存在、1002=账号已禁用，HTTP 没有这些语义。</p>
 */
@Getter
@AllArgsConstructor
public enum ErrorCode {

    SUCCESS(200, "success"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未认证，请先登录"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    INTERNAL_ERROR(500, "系统内部错误"),
    USER_NOT_FOUND(1001, "用户不存在"),
    USER_DISABLED(1002, "账号已禁用"),
    USERNAME_EXISTS(1003, "用户名已存在"),
    ROLE_NOT_FOUND(1004, "角色不存在"),
    INVALID_CREDENTIALS(1005, "用户名或密码错误"),
    PERMISSION_DENIED(1006, "权限不足，无法访问该资源");

    private final int code;
    private final String message;
}
