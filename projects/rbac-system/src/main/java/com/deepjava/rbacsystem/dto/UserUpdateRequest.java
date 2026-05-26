package com.deepjava.rbacsystem.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新用户请求体 — 接收 PUT /api/v1/users/{id} 的请求数据
 *
 * <h3>学习要点：创建 vs 更新 DTO 的设计取舍</h3>
 *
 * <p><b>为什么创建和更新用不同的 DTO？</b>
 * <ul>
 *   <li>创建时 username/password 必填（@NotBlank），更新时这两个字段通常不允许修改</li>
 *   <li>更新 DTO 字段全部可选（null = 不更新），创建 DTO 核心字段必填</li>
 *   <li>分开维护，各自演进，不相互耦合</li>
 * </ul>
 * </p>
 *
 * <p><b>Partial Update（局部更新）设计</b>：<br>
 * 字段为 null 时不更新，Service 层使用 MyBatis-Plus {@code updateById}，<br>
 * MP 默认忽略 null 字段（{@code UPDATE_NON_NULL} 策略），实现局部更新。<br>
 * 注意：MP 默认不更新空字符串，需要用 {@code Wrappers.lambdaUpdate()} 显式指定。</p>
 *
 * <p><b>面试题：PATCH vs PUT 的区别？</b><br>
 * PUT = 全量替换（未传字段置空）；PATCH = 局部更新（未传字段保持不变）。<br>
 * 企业项目通常用 PUT + null-ignore 策略模拟 PATCH 效果，实现简单。<br>
 * 严格 RESTful 应用才会区分 PUT 和 PATCH。</p>
 */
@Data
public class UserUpdateRequest {

    /** 昵称：可选，为 null 时不修改 */
    @Size(max = 50, message = "昵称最长 50 字符")
    private String nickname;

    /** 邮箱：可选，为 null 时不修改 */
    @Email(message = "邮箱格式不正确")
    private String email;

    /** 手机号：可选，为 null 时不修改 */
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /**
     * 账号状态：1=启用 0=禁用，为 null 时不修改
     * <p>管理员通过此字段启禁用账号，禁用后 JWT 校验阶段会拒绝请求（UserDetailsService 检查 status）。</p>
     */
    private Integer status;
}
