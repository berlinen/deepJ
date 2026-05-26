package com.deepjava.rbacsystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统用户实体 — 对应 sys_user 表
 *
 * <p>学习要点：
 * <ul>
 *   <li>{@code @TableName("sys_user")} — 指定表名，当类名与表名不一致时必须标注</li>
 *   <li>{@code @TableId(type = IdType.AUTO)} — 使用数据库自增主键，
 *   INSERT 后 MP 自动回填 id 字段（JDBC getGeneratedKeys）</li>
 *   <li>{@code @EqualsAndHashCode(callSuper = true)} — 继承 BaseEntity 时，
 *   equals/hashCode 必须包含父类字段，否则两个相同内容但不同 version 的实体会被误判为相等</li>
 *   <li>password 字段存储 BCrypt 哈希，永远不要明文存储密码</li>
 * </ul>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String nickname;

    private String email;

    private String phone;

    /** 1:启用 0:禁用 */
    private Integer status;
}
