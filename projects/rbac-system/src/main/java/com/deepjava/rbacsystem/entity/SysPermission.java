package com.deepjava.rbacsystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 权限实体 — 对应 sys_permission 表，支持菜单/按钮/API 三种粒度
 *
 * <p>学习要点：
 * <ul>
 *   <li>permCode：权限编码采用 "资源:操作" 格式（如 user:list, user:create），
 *   对应 Spring Security 的 hasAuthority('user:list') 判断</li>
 *   <li>resourceUrl + method：将权限绑定到具体 API 端点，
 *   用于动态 RBAC 鉴权（根据请求 URL + HTTP 方法反查所需权限）</li>
 *   <li>parentId：支持菜单树形结构，0 表示顶层菜单</li>
 * </ul>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_permission")
public class SysPermission extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String permName;

    /** 权限编码，如 user:list、user:create */
    private String permCode;

    /** 对应 API URL，如 /api/v1/users */
    private String resourceUrl;

    /** HTTP 方法：GET/POST/PUT/DELETE */
    private String method;

    /** 父权限 ID（菜单树结构） */
    private Long parentId;

    private Integer sortOrder;
}
