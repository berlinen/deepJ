package learning.foundation.oop.entity;

import java.time.Instant;
import java.util.Objects;

/**
 * RBAC 练习用的领域实体基类。
 *
 * <p>
 * 设计约束：
 * </p>
 * <ul>
 * <li>以业务 ID 作为实体的身份（identity），用于 equals/hashCode。</li>
 * <li>ID 必须非空：避免「先放入 HashSet，再补 ID 导致 hashCode 变化」等工程事故。</li>
 * <li>时间字段使用 {@link Instant}（UTC 时间线），避免时区语义混乱。</li>
 * </ul>
 */
public abstract class BaseEntity {
    private final String id;
    private final Instant createTime;
    private final Instant updateTime;
    private final boolean deleted;

    /**
     * 创建实体基类。
     *
     * @param id         业务 ID（非空）
     * @param createTime 创建时间（非空）
     * @param updateTime 更新时间（非空）
     * @param deleted    是否软删除
     */
    protected BaseEntity(String id, Instant createTime, Instant updateTime, boolean deleted) {
        this.id = requireText(id, "id");
        this.createTime = Objects.requireNonNull(createTime, "createTime must not be null");
        this.updateTime = Objects.requireNonNull(updateTime, "updateTime must not be null");
        this.deleted = deleted;
    }

    /**
     * 复用的文本参数校验。
     *
     * @param value 字段值
     * @param fieldName 字段名
     * @return 原值
     */
    protected static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }

    /**
     * @return 业务 ID（非空）
     */
    public final String getId() {
        return id;
    }

    /**
     * @return 创建时间（非空）
     */
    public final Instant getCreateTime() {
        return createTime;
    }

    /**
     * @return 更新时间（非空）
     */
    public final Instant getUpdateTime() {
        return updateTime;
    }

    /**
     * @return 是否已软删除
     */
    public final boolean isDeleted() {
        return deleted;
    }

    /**
     * @return 便于子类复用的基础字段摘要
     */
    protected final String baseSummary() {
        return "id='" + id + '\'' +
                ", createTime=" + createTime +
                ", updateTime=" + updateTime +
                ", deleted=" + deleted;
    }

    @Override
    public final boolean equals(Object o) {
        // 自反性
        if (this == o)
            return true;
        // 对称性
        if (o == null || getClass() != o.getClass())
            return false;
        // 传递性
        BaseEntity baseEntity = (BaseEntity) o;
        // 等价性
        return id.equals(baseEntity.id);
    }

    @Override
    public final int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + '{' + baseSummary() + '}';
    }

}
