package com.deepjava.rbacsystem.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建角色请求体 — 接收 POST /api/v1/roles 的请求数据
 */
@Data
public class RoleCreateRequest {

    /** 角色显示名称 */
    @NotBlank(message = "角色名称不能为空")
    @Size(max = 50, message = "角色名称最长 50 字符")
    private String roleName;

    /**
     * 角色编码：ROLE_ 前缀 + 大写字母，如 ROLE_ADMIN
     * <p>Spring Security hasRole('ADMIN') 会自动拼接 ROLE_ 前缀。</p>
     */
    @NotBlank(message = "角色编码不能为空")
    @Pattern(regexp = "^ROLE_[A-Z_]+$", message = "角色编码必须以 ROLE_ 开头，后跟大写字母和下划线")
    private String roleCode;

    @Size(max = 200, message = "描述最长 200 字符")
    private String description;
}
