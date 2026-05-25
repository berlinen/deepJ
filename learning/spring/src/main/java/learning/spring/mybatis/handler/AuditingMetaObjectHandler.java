package learning.spring.mybatis.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import learning.spring.mybatis.entity.BaseEntity;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 审计字段自动填充处理器。
 * <p>
 * 配合 {@link BaseEntity} 的 {@code @TableField(fill = FieldFill.INSERT/UPDATE)} 使用。
 * MyBatis-Plus 在执行 insert/update 时自动调用对应方法，免去手动 set。
 * <p>
 * <b>企业实践</b>：
 * <ul>
 *   <li>createdBy / updatedBy 从 SecurityContext 取当前登录用户</li>
 *   <li>version 字段由 OptimisticLockerInnerInterceptor 管理，这里跳过</li>
 *   <li>updatedBy 使用 INSERT_UPDATE 策略，insert 和 update 都填充</li>
 * </ul>
 */
@Component
public class AuditingMetaObjectHandler implements MetaObjectHandler {

    private static final String SYSTEM_USER = "system";

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        String operator = currentOperator();
        this.strictInsertFill(metaObject, "createdAt", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "updatedAt", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "createdBy", String.class, operator);
        this.strictInsertFill(metaObject, "updatedBy", String.class, operator);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
        this.strictUpdateFill(metaObject, "updatedBy", String.class, currentOperator());
    }

    /**
     * 从 Spring Security 上下文获取当前操作人。
     * 未登录（如系统任务、测试环境）回退为 "system"。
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
