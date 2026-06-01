package learning.spring.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 错误码枚举 — 统一管理业务错误码
 *
 * <h3>学习要点</h3>
 * <p>错误码分段设计（和 HTTP 状态码对齐思路）：
 * <ul>
 *   <li>200 — 成功</li>
 *   <li>400-499 — 客户端错误（参数错、未认证、无权限）</li>
 *   <li>500-599 — 服务端错误</li>
 *   <li>1000+ — 业务自定义错误（用户不存在、余额不足等）</li>
 * </ul>
 *
 * <p><b>为什么用枚举而不用 int 常量？</b><br>
 * 类型安全：方法参数传 ErrorCode 不可能传错数字，传 int 可能传任意数字。</p>
 *
 * @author deepJava 学习练习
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

    // ---- 业务自定义错误码 1000+ ----
    USER_NOT_FOUND(1001, "用户不存在"),
    USER_DISABLED(1002, "账号已禁用"),
    USERNAME_EXISTS(1003, "用户名已存在"),
    ROLE_NOT_FOUND(1004, "角色不存在"),
    INVALID_CREDENTIALS(1005, "用户名或密码错误"),
    PERMISSION_DENIED(1006, "权限不足，无法访问该资源");

    /** 错误码数值 */
    private final int code;

    /** 人可读的错误描述 */
    private final String message;
}
