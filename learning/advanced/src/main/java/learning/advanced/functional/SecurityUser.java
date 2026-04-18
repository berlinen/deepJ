package learning.advanced.functional;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;

/**
 * 权限校验练习用的最小用户上下文（非持久化实体）。
 *
 * <p>仅包含角色集合与权限集合，供 {@link PermissionChecker} 使用。</p>
 */
public final class SecurityUser {

    private final String username;
    private final Set<String> roles;
    private final Set<String> permissions;

    /**
     * @param username 用户名（非空）
     * @param roles 角色集合（可为 null，视为空集）
     * @param permissions 权限集合（可为 null，视为空集）
     */
    public SecurityUser(String username, Set<String> roles, Set<String> permissions) {
        this.username = Objects.requireNonNull(username, "username must not be null");
        this.roles = roles == null ? Set.of() : Set.copyOf(roles);
        this.permissions = permissions == null ? Set.of() : Set.copyOf(permissions);
    }

    /**
     * @return 用户名
     */
    public String getUsername() {
        return username;
    }

    /**
     * @return 角色集合（只读）
     */
    public Set<String> getRoles() {
        return Collections.unmodifiableSet(roles);
    }

    /**
     * @return 权限集合（只读）
     */
    public Set<String> getPermissions() {
        return Collections.unmodifiableSet(permissions);
    }

    /**
     * @param role 角色名（非空）
     * @return 是否拥有该角色
     */
    public boolean hasRole(String role) {
        return roles.contains(Objects.requireNonNull(role, "role must not be null"));
    }

    /**
     * @param permission 权限码（非空）
     * @return 是否拥有该权限
     */
    public boolean hasPermission(String permission) {
        return permissions.contains(Objects.requireNonNull(permission, "permission must not be null"));
    }
}
