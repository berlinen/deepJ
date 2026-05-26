package com.deepjava.rbacsystem.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 公共基类 — 所有实体的审计字段、乐观锁、逻辑删除统一管理
 *
 * <h3>学习要点</h3>
 * <p><b>1. 为什么抽取基类？</b><br>
 * 企业系统中几乎每张业务表都需要 created_at / updated_at / created_by / updated_by 审计字段，
 * 以及逻辑删除（is_deleted）和乐观锁（version）。如果每张表都手写，容易遗漏且不统一。
 * 抽取到 BaseEntity，所有实体继承后即自动获得这些能力。</p>
 *
 * <p><b>2. 审计字段填充原理（@TableField + fill）</b><br>
 * {@code @TableField(fill = FieldFill.INSERT)} 告诉 MyBatis-Plus：“插入时帮我填这个字段”。
 * 具体填充逻辑在 {@link com.deepjava.rbacsystem.config.AuditingMetaObjectHandler}，
 * 它实现了 MetaObjectHandler 接口，在 INSERT/UPDATE 时被 MP 框架回调。<br>
 * - INSERT: 填充 createdAt + updatedAt + createdBy + updatedBy<br>
 * - UPDATE: 只填充 updatedAt + updatedBy</p>
 *
 * <p><b>3. 乐观锁（@Version）</b><br>
 * 并发更新同一条记录时，先 SELECT 获得 version，再 UPDATE ... WHERE version = 旧版本。
 * 如果 version 已被其他事务修改，UPDATE 影响行数为 0，返回 false。<br>
 * 注意：必须注册 OptimisticLockerInnerInterceptor 插件才能生效。</p>
 *
 * <p><b>4. 逻辑删除（@TableLogic）</b><br>
 * 标注后，所有 MP 的查询/更新/删除方法自动追加 WHERE is_deleted = 0。<br>
 * deleteById() 实际执行 UPDATE ... SET is_deleted = 1 而不是 DELETE。<br>
 * 面试常问：逻辑删除的好处？（数据可恢复、关联查询不丢数据、审计追溯）</p>
 */
@Data
public abstract class BaseEntity {

    /** 创建时间 — INSERT 时由 MetaObjectHandler 自动填充 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 — INSERT 和 UPDATE 时都会自动填充 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 创建人 — 从 SecurityContext 取当前登录用户名，未登录时为 "system" */
    @TableField(fill = FieldFill.INSERT)
    private String createdBy;

    /** 最后修改人 — INSERT 和 UPDATE 时都会自动填充 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    /**
     * 乐观锁版本号
     * <p>每次 UPDATE 时 MP 自动将 version+1 并在 WHERE 条件中带上旧版本号。
     * 并发场景：A 和 B 同时读到 version=0，A 先更新成功 version→1，
     * B 再更新时 WHERE version=0 匹配不到，返回 false。</p>
     */
    @Version
    private Integer version;

    /**
     * 逻辑删除标志：0=未删除，1=已删除
     * <p>MP 自动在所有查询/更新/删除 SQL 中追加 WHERE is_deleted = 0。
     * deleteById() 变为 UPDATE SET is_deleted = 1。</p>
     */
    @TableLogic
    private Integer isDeleted;
}
