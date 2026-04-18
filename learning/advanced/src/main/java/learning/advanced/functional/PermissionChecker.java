package learning.advanced.functional;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * RBAC 权限校验：基于 {@link Predicate}{@code <}{@link SecurityUser}{@code >} 的组合（阶段二 · 模块二）。
 *
 * <p>示例：</p>
 *
 * <pre>{@code
 * Predicate<SecurityUser> checker =
 *     PermissionChecker.hasRole("admin").and(PermissionChecker.hasPermission("USER_DELETE"));
 * boolean ok = checker.test(user);
 * }</pre>
 */
public final class PermissionChecker {

    private PermissionChecker() {
        throw new AssertionError("No instances.");
    }

    /**
     * 要求用户拥有指定角色。
     *
     * @param role 角色名（非空）
     * @return 谓词
     */
    public static Predicate<SecurityUser> hasRole(String role) {
        Objects.requireNonNull(role, "role must not be null");
        return user -> user != null && user.hasRole(role);
    }

    /**
     * 要求用户拥有指定权限码。
     *
     * @param permission 权限码（非空）
     * @return 谓词
     */
    public static Predicate<SecurityUser> hasPermission(String permission) {
        Objects.requireNonNull(permission, "permission must not be null");
        return user -> user != null && user.hasPermission(permission);
    }

    /**
     * 任一角色满足即可（对应 {@link Predicate#or} 的便捷工厂）。
     *
     * @param first 第一个角色谓词
     * @param second 第二个角色谓词
     * @return first.or(second)
     */
    public static Predicate<SecurityUser> anyRole(Predicate<SecurityUser> first, Predicate<SecurityUser> second) {
        Objects.requireNonNull(first, "first must not be null");
        Objects.requireNonNull(second, "second must not be null");
        return first.or(second);
    }
}
