package learning.advanced.collection;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * RBAC 用户列表复杂排序演示（阶段二 · 模块一）。
 *
 * <p>排序规则：</p>
 * <ol>
 *   <li>角色数量降序</li>
 *   <li>创建时间升序</li>
 *   <li>用户名字典序升序</li>
 * </ol>
 */
public final class RbacUserSort {

    private RbacUserSort() {
        throw new AssertionError("No instances.");
    }

    /**
     * 不可变用户视图（仅用于排序练习，非持久化实体）。
     */
    public static final class User {
        private final String username;
        private final int roleCount;
        private final Instant createTime;

        /**
         * @param username 用户名（非空）
         * @param roleCount 角色数量（必须 &gt;= 0）
         * @param createTime 创建时间（非空）
         */
        public User(String username, int roleCount, Instant createTime) {
            this.username = Objects.requireNonNull(username, "username must not be null");
            if (roleCount < 0) throw new IllegalArgumentException("roleCount must be >= 0");
            this.roleCount = roleCount;
            this.createTime = Objects.requireNonNull(createTime, "createTime must not be null");
        }

        /**
         * @return 用户名
         */
        public String getUsername() {
            return username;
        }

        /**
         * @return 角色数量
         */
        public int getRoleCount() {
            return roleCount;
        }

        /**
         * @return 创建时间
         */
        public Instant getCreateTime() {
            return createTime;
        }
    }

    /**
     * 按规则排序并返回新列表（不修改入参）。
     *
     * @param users 用户列表（非空列表，元素非空）
     * @return 排序后的新列表
     */
    public static List<User> sortUsers(List<User> users) {
        Objects.requireNonNull(users, "users must not be null");
        List<User> copy = new ArrayList<>(users);
        Comparator<User> comparator =
                Comparator.comparingInt(User::getRoleCount)
                        .reversed()
                        .thenComparing(User::getCreateTime)
                        .thenComparing(User::getUsername);
        copy.sort(comparator);
        return List.copyOf(copy);
    }
}
