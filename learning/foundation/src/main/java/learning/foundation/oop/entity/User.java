package learning.foundation.oop.entity;

import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 用户实体（RBAC 练习）。
 */
public final class User extends BaseEntity {
    private final String username;
    private final String displayName;
    private final Set<Role> roles;

    private User(Builder builder) {
        super(builder.id, builder.createTime, builder.updateTime, builder.deleted);
        this.username = requireText(builder.username, "username");
        this.displayName = requireText(builder.displayName, "displayName");
        this.roles = immutableRoles(builder.roles);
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
     * @return 用户拥有的角色集合（只读）
     */
    public Set<Role> getRoles() {
        return roles;
    }

    /**
     * 判断用户是否拥有指定角色名。
     *
     * @param roleName 角色名
     * @return 是否拥有
     */
    public boolean hasRole(String roleName) {
        String expectedName = requireText(roleName, "roleName");
        for (Role role : roles) {
            if (role.getName().equals(expectedName)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断用户是否通过角色间接拥有指定权限。
     *
     * @param permissionCode 权限码
     * @return 是否拥有
     */
    public boolean hasPermission(String permissionCode) {
        String expectedCode = requireText(permissionCode, "permissionCode");
        for (Role role : roles) {
            if (role.hasPermission(expectedCode)) {
                return true;
            }
        }
        return false;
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
        private final Set<Role> roles = new LinkedHashSet<>();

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
         * 批量设置角色集合。Builder 内部会做去重与防御性拷贝。
         *
         * @param roles 角色集合
         * @return builder
         */
        public Builder roles(Collection<Role> roles) {
            Objects.requireNonNull(roles, "roles must not be null");
            roles.forEach(this::addRole);
            return this;
        }

        /**
         * 添加单个角色。
         *
         * @param role 角色
         * @return builder
         */
        public Builder addRole(Role role) {
            this.roles.add(Objects.requireNonNull(role, "role must not be null"));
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

    private static Set<Role> immutableRoles(Set<Role> roles) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(roles));
    }

    @Override
    public String toString() {
        return "User{" +
                baseSummary() +
                ", username='" + username + '\'' +
                ", displayName='" + displayName + '\'' +
                ", rolesCount=" + roles.size() +
                '}';
    }
}
