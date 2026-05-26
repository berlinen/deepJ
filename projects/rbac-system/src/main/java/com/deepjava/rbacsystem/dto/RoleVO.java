package com.deepjava.rbacsystem.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色视图对象 — 对外返回的角色数据，包含关联的权限编码列表
 */
@Data
public class RoleVO {

    private Long id;

    /** 角色显示名称，如"超级管理员" */
    private String roleName;

    /** 角色编码，如 ROLE_ADMIN */
    private String roleCode;

    private String description;

    /** 该角色拥有的权限编码列表，如 ["user:list", "user:create"] */
    private List<String> permCodes;

    private LocalDateTime createdAt;
}
