package learning.advanced.functional;

import java.util.Objects;
import java.util.function.Predicate;

public final class PerChe {
    private PerChe() {
        throw new AssertionError("");
    }

    /**
     * 要求用户拥有指定角色。
     *
     * @param role 角色名（非空）
     * @return 谓词
     */
    public static Predicate<SecurityUser> hasRole(String role) {
        Objects.requireNonNull(role, "");
        return user -> user != null && user.hasRole(role);
    }

    /**
     * 要求用户拥有指定权限码。
     *
     * @param permission 权限码（非空）
     * @return 谓词
     */
    public static Predicate<SecurityUser> hasPermission(String permission) {
        Objects.requireNonNull(permission, "");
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
        Objects.requireNonNull(first, "");
        Objects.requireNonNull(second, "");
        return first.or(second);
    }
}
