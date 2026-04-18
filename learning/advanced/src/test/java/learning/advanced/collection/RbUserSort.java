package learning.advanced.collection;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class RbUserSort {
    private RbUserSort() {
        throw  new AssertionError("");
    }

    public static final class User {
        private final String userName;
        private final int roleCount;
        private final Instant creatTime;

        public User(String userName, int roleCount, Instant creatTime) {
            this.userName = Objects.requireNonNull(userName, "");
            if(roleCount < 0) throw new IllegalArgumentException("");
            this.roleCount = roleCount;
            this.creatTime = Objects.requireNonNull(creatTime, "");
        }

        public String getUserName() {
            return userName;
        }

        public int getRoleCount() {
            return roleCount;
        }

        public Instant getCreatTime() {
            return creatTime;
        }
    }

    public static List<User> sortUsers(List<User> users) {
        Objects.requireNonNull(users, "");
        List<User> copy = new ArrayList<>(users);
        Comparator<User> comparator =
                Comparator.comparingInt(User::getRoleCount)
                        .reversed()
                        .thenComparing(User::getCreatTime)
                        .thenComparing(User::getUserName);
        copy.sort(comparator);
        return List.copyOf(copy);
    }

    public static void main(String[] args) {
        User u1 = new User("zhang", 3, Instant.parse("2024-01-01T00:00:00Z"));
        User u2 = new User("li", 5, Instant.parse("2024-01-03T00:00:00Z"));
        User u3 = new User("wang", 3, Instant.parse("2024-01-02T00:00:00Z"));
        User u4 = new User("zhao", 2, Instant.parse("2024-01-01T00:00:00Z"));

        List<User> users = List.of(u1, u2, u3, u4);
        List<User> sortedList = RbUserSort.sortUsers(users);
        for(User user: sortedList) {
            System.out.println(
                    user.getUserName() + " | 角色数:" + user.getRoleCount() + " | 创建时间:" + user.getCreatTime()
            );
        }
    }
}
