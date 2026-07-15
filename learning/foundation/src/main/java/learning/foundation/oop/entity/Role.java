package learning.foundation.oop.entity;

import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 角色实体（RBAC 练习）。
 */
public final class Role extends BaseEntity {
    private final String name;
    private final Set<Permission> permissions;

    private Role(Builder builder) {
        super(builder.id, builder.createTime, builder.updateTime, builder.deleted);
        this.name = requireText(builder.name, "name");
        this.permissions = immutablePermissions(builder.permissions);
    }

    /**
     * @return 角色名（非空）
     */
    public String getName() {
        return name;
    }

    /**
     * @return 角色拥有的权限集合（只读）
     */
    public Set<Permission> getPermissions() {
        return permissions;
    }

    /**
     * 判断角色是否拥有指定权限码。
     *
     * @param permissionCode 权限码
     * @return 是否拥有
     */
    public boolean hasPermission(String permissionCode) {
        String expectedCode = requireText(permissionCode, "permissionCode");
        for (Permission permission : permissions) {
            if (permission.getCode().equals(expectedCode)) {
                return true;
            }
        }
        return false;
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
        private final Set<Permission> permissions = new LinkedHashSet<>();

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
         * 批量设置权限集合。Builder 内部会做去重与防御性拷贝。
         *
         * @param permissions 权限集合
         * @return builder
         */
        public Builder permissions(Collection<Permission> permissions) {
            Objects.requireNonNull(permissions, "permissions must not be null");
            permissions.forEach(this::addPermission);
            return this;
        }

        /**
         * 添加单个权限。
         *
         * @param permission 权限
         * @return builder
         */
        public Builder addPermission(Permission permission) {
            this.permissions.add(Objects.requireNonNull(permission, "permission must not be null"));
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

    private static Set<Permission> immutablePermissions(Set<Permission> permissions) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(permissions));
    }

    @Override
    public String toString() {
        return "Role{" +
                baseSummary() +
                ", name='" + name + '\'' +
                ", permissionsCount=" + permissions.size() +
                '}';
    }
}
