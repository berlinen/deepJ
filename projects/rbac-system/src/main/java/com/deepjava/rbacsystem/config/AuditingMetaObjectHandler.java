package com.deepjava.rbacsystem.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 审计字段自动填充 — 配合 BaseEntity 的 @TableField(fill) 注解
 *
 * <h3>学习要点</h3>
 * <p><b>1. 触发时机</b><br>
 * MyBatis-Plus 在执行 INSERT 时调用 insertFill()，执行 UPDATE 时调用 updateFill()。
 * 这是 MP 框架级别的回调，不需要手动调用，只需注册为 Spring Bean。</p>
 *
 * <p><b>2. strict 模式 vs 非 strict 模式</b><br>
 * - strictInsertFill / strictUpdateFill：只在字段值为 null 时填充，不会覆盖已有值。<br>
 * - setFieldValByName：强制填充，无论字段是否为 null。<br>
 * 企业实践推荐 strict 模式，避免意外覆盖。</p>
 *
 * <p><b>3. 当前操作人获取</b><br>
 * 从 SecurityContextHolder 获取当前登录用户名。
 * 如果未登录（如系统定时任务、初始化脚本），回退到 "system"。<br>
 * 面试追问：如何确保 SecurityContext 在异步线程中也可用？
 * （SecurityContextHolder.MODE_INHERITABLETHREADLOCAL 或 TaskDecorator）</p>
 */
@Slf4j
@Component
public class AuditingMetaObjectHandler implements MetaObjectHandler {

    private static final String SYSTEM_USER = "system";

    /** INSERT 时填充：创建时间 + 更新时间 + 创建人 + 修改人 */
    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        String operator = currentOperator();
        this.strictInsertFill(metaObject, "createdAt", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "updatedAt", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "createdBy", String.class, operator);
        this.strictInsertFill(metaObject, "updatedBy", String.class, operator);
    }

    /** UPDATE 时填充：只更新时间 + 修改人（创建时间/创建人不变） */
    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
        this.strictUpdateFill(metaObject, "updatedBy", String.class, currentOperator());
    }

    /**
     * 获取当前操作人用户名
     * <p>从 SecurityContext 中读取已认证用户。未登录或匿名用户返回 "system"。</p>
     */
    private String currentOperator() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()
                && !"anonymousUser".equals(auth.getPrincipal())) {
            return auth.getName();
        }
        return SYSTEM_USER;
    }
}
