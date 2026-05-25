package learning.spring.mybatis.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 实体公共基类：审计字段 + 乐观锁 + 逻辑删除。
 * <p>
 * 企业项目中所有表都应包含这些通用字段：
 * <ul>
 *   <li>{@code createdAt / updatedAt}：记录创建和最后修改时间</li>
 *   <li>{@code createdBy / updatedBy}：操作人审计</li>
 *   <li>{@code version}：乐观锁版本号，防止并发覆盖</li>
 *   <li>{@code isDeleted}：逻辑删除标记，数据可恢复</li>
 * </ul>
 */
@Data
public abstract class BaseEntity {

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableField(fill = FieldFill.INSERT)
    private String createdBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    /** 乐观锁版本号，由 OptimisticLockerInnerInterceptor 自动管理 */
    @Version
    private Integer version;

    /** 逻辑删除：0=未删除，1=已删除。框架自动追加过滤条件 */
    @TableLogic
    private Integer isDeleted;
}
