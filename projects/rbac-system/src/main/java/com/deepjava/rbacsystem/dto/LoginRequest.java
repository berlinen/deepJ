package com.deepjava.rbacsystem.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 登录请求 DTO
 *
 * <p>学习要点：<br>
 * - @NotBlank：参数校验注解，不能为 null/空字符串<br>
 * - @Data：Lombok 生成 getter/setter/equals/hashCode/toString<br>
 * - DTO 不等于 Entity：DTO 是 API 层的数据传输对象，Entity 是数据库映射<br>
 *   分离的好处：数据库字段变化不影响 API 契约</p>
 */
@Data
public class LoginRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;
}
