package learning.foundation.oop.entity;

import java.time.Instant;
import java.util.Objects;

/**
 * 用户实体（RBAC 练习）。
 */
public final class User extends BaseEntity {
    private final String username;
    private final String displayName;

    private User(Builder builder) {
        super(builder.id, builder.createTime, builder.updateTime, builder.deleted);
        this.username = Objects.requireNonNull(builder.username, "username must not be null");
        this.displayName = Objects.requireNonNull(builder.displayName, "displayName must not be null");
    }

    /**
     * @return 登录名（非空）
     */
    public String getUsername() {
        return username;
    }

    /**
     * @return 展示名（非空）
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * @return 创建 {@link User} 的构建器
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * {@link User} 构建器。
     */
    public static final class Builder {
        private String id;
        private Instant createTime;
        private Instant updateTime;
        private boolean deleted;
        private String username;
        private String displayName;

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
         * @param username 登录名（非空）
         * @return builder
         */
        public Builder username(String username) {
            this.username = username;
            return this;
        }

        /**
         * @param displayName 展示名（非空）
         * @return builder
         */
        public Builder displayName(String displayName) {
            this.displayName = displayName;
            return this;
        }

        /**
         * 构建用户。
         *
         * @return user
         */
        public User build() {
            if (createTime == null) createTime = Instant.now();
            if (updateTime == null) updateTime = createTime;
            return new User(this);
        }
    }
}

