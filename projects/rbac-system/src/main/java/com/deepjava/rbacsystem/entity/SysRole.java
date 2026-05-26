package com.deepjava.rbacsystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色实体 — 对应 sys_role 表
 *
 * <p>RBAC 模型中的核心概念：用户 → 角色 → 权限。
 * 角色是用户和权限之间的桥梁，一个用户可拥有多个角色，一个角色可包含多个权限。
 * role_code 采用 ROLE_ 前缀命名规范（如 ROLE_ADMIN），与 Spring Security 的
 * hasRole('ADMIN') 方法兼容（Spring Security 自动加 ROLE_ 前缀）。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role")
public class SysRole extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String roleName;

    /** 角色编码，如 ROLE_ADMIN */
    private String roleCode;

    private String description;
}
