package learning.foundation.oop.entity;

import java.time.Instant;
import java.util.Objects;

/**
 * 角色实体（RBAC 练习）。
 */
public final class Role extends BaseEntity {
    private final String name;

    private Role(Builder builder) {
        super(builder.id, builder.createTime, builder.updateTime, builder.deleted);
        this.name = Objects.requireNonNull(builder.name, "name must not be null");
    }

    /**
     * @return 角色名（非空）
     */
    public String getName() {
        return name;
    }

    /**
     * @return 创建 {@link Role} 的构建器
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * {@link Role} 构建器。
     */
    public static final class Builder {
        private String id;
        private Instant createTime;
        private Instant updateTime;
        private boolean deleted;
        private String name;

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
         * @param name 角色名（非空）
         * @return builder
         */
        public Builder name(String name) {
            this.name = name;
            return this;
        }

        /**
         * @return role
         */
        public Role build() {
            if (createTime == null) createTime = Instant.now();
            if (updateTime == null) updateTime = createTime;
            return new Role(this);
        }
    }
}

