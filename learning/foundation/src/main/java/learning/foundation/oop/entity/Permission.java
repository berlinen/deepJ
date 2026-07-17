package learning.foundation.oop.entity;

import java.time.Instant;
import java.util.Objects;

/**
 * 权限实体（RBAC 练习）。
 */
public final class Permission extends BaseEntity {
    private final String code;
    private final String description;

    private Permission(Builder builder) {
        super(builder.id, builder.createTime, builder.updateTime, builder.deleted);
        this.code = requireText(builder.code, "code");
        this.description = requireText(builder.description, "description");
    }

    /**
     * @return 权限码（非空）
     */
    public String getCode() {
        return code;
    }

    /**
     * @return 权限描述（非空）
     */
    public String getDescription() {
        return description;
    }

    /**
     * @return 创建 {@link Permission} 的构建器
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * {@link Permission} 构建器。
     */
    public static final class Builder {
        private String id;
        private Instant createTime;
        private Instant updateTime;
        private boolean deleted;
        private String code;
        private String description;

        private Builder() {}

        /**
         * @param id 业务 ID（非空）
         * @return builder
         */
        public Builder id(String id) {
            this.id = id;
            return this;
        }

        /**
         * @param createTime 创建时间（非空）
         * @return builder
         */
        public Builder createTime(Instant createTime) {
            this.createTime = createTime;
            return this;
        }

        /**
         * @param updateTime 更新时间（非空）
         * @return builder
         */
        public Builder updateTime(Instant updateTime) {
            this.updateTime = updateTime;
            return this;
        }

        /**
         * @param deleted 是否软删除
         * @return builder
         */
        public Builder deleted(boolean deleted) {
            this.deleted = deleted;
            return this;
        }

        /**
         * @param code 权限码（非空）
         * @return builder
         */
        public Builder code(String code) {
            this.code = code;
            return this;
        }

        /**
         * @param description 权限描述（非空）
         * @return builder
         */
        public Builder description(String description) {
            this.description = description;
            return this;
        }

        /**
         * @return permission
         */
        public Permission build() {
            if (createTime == null) createTime = Instant.now();
            if (updateTime == null) updateTime = createTime;
            return new Permission(this);
        }
    }

    @Override
    public String toString() {
        return "Permission{" +
                baseSummary() +
                ", code='" + code + '\'' +
                ", description='" + description + '\'' +
                '}';
    }
}
