package com.deepjava.rbacsystem.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建用户请求体 — 接收 POST /api/v1/users 的请求数据
 *
 * <h3>学习要点：Spring Validation 参数校验</h3>
 *
 * <p><b>常用校验注解</b>：
 * <ul>
 *   <li>{@code @NotBlank} — 不能为 null，不能为空字符串，不能全是空白字符</li>
 *   <li>{@code @NotNull} — 不能为 null（允许空字符串）</li>
 *   <li>{@code @Size} — 限制字符串长度或集合大小</li>
 *   <li>{@code @Email} — 邮箱格式校验</li>
 *   <li>{@code @Pattern} — 正则表达式校验</li>
 *   <li>{@code @Min} / {@code @Max} — 数值范围</li>
 * </ul>
 * </p>
 *
 * <p><b>如何触发校验？</b><br>
 * Controller 方法参数加 {@code @Valid} 或 {@code @Validated}：<br>
 * {@code public Result<Long> createUser(@Valid @RequestBody UserCreateRequest req)}<br>
 * 校验失败时 Spring 抛出 {@code MethodArgumentNotValidException}，<br>
 * 由 {@link com.deepjava.rbacsystem.common.GlobalExceptionHandler} 统一处理。</p>
 *
 * <p><b>@Valid vs @Validated 区别</b>：<br>
 * {@code @Valid}（JSR-303）：标准 Bean 校验，不支持分组。<br>
 * {@code @Validated}（Spring）：支持分组校验（创建/更新用不同规则）。<br>
 * 大多数场景 {@code @Valid} 足够；需要分组时用 {@code @Validated}。</p>
 *
 * <p><b>面试题：如何对嵌套对象做级联校验？</b><br>
 * 父对象的嵌套字段加 {@code @Valid}，Spring 会递归进入嵌套对象校验。</p>
 */
@Data
public class UserCreateRequest {

    /**
     * 用户名：3-50 字符，只允许字母、数字、下划线
     */
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度 3-50")
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "用户名只能包含字母、数字、下划线")
    private String username;

    /**
     * 密码：6-100 字符（系统内部会 BCrypt 加密存储）
     */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 100, message = "密码长度 6-100")
    private String password;

    /** 昵称：可选 */
    @Size(max = 50, message = "昵称最长 50 字符")
    private String nickname;

    /** 邮箱：可选，格式校验 */
    @Email(message = "邮箱格式不正确")
    private String email;

    /** 手机号：可选，11 位数字 */
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
}
