package learning.advanced.functional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PermissionChecker（Predicate 组合）")
class PermissionCheckerTest {

    @Test
    void has_role_and_has_permission_chain() {
        SecurityUser user =
                new SecurityUser("alice", Set.of("admin"), Set.of("USER_DELETE", "USER_READ"));

        Predicate<SecurityUser> checker =
                PermissionChecker.hasRole("admin").and(PermissionChecker.hasPermission("USER_DELETE"));

        assertTrue(checker.test(user));
    }

    @Test
    void and_not_satisfied() {
        SecurityUser user = new SecurityUser("bob", Set.of("user"), Set.of("USER_READ"));
        Predicate<SecurityUser> checker =
                PermissionChecker.hasRole("admin").and(PermissionChecker.hasPermission("USER_DELETE"));
        assertFalse(checker.test(user));
    }

    @Test
    void or_combination() {
        SecurityUser user = new SecurityUser("u", Set.of("guest"), Set.of());
        Predicate<SecurityUser> checker =
                PermissionChecker.hasRole("admin").or(PermissionChecker.hasRole("guest"));
        assertTrue(checker.test(user));
    }

    @Test
    void negate() {
        SecurityUser user = new SecurityUser("u", Set.of("user"), Set.of());
        Predicate<SecurityUser> notAdmin = PermissionChecker.hasRole("admin").negate();
        assertTrue(notAdmin.test(user));
    }

    @Test
    void null_user_fails_checks() {
        assertFalse(PermissionChecker.hasRole("admin").test(null));
        assertFalse(PermissionChecker.hasPermission("X").test(null));
    }
}
