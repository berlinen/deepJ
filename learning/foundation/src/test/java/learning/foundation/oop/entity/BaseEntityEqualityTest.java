package learning.foundation.oop.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("BaseEntity equals/hashCode 契约（基于业务 ID）")
class BaseEntityEqualityTest {

    @Test
    void same_class_same_id_should_be_equal_and_hash_same() {
        Instant now = Instant.parse("2026-04-16T00:00:00Z");

        User u1 = User.builder()
                .id("u_1")
                .createTime(now)
                .updateTime(now)
                .username("alice")
                .displayName("Alice")
                .build();

        User u2 = User.builder()
                .id("u_1")
                .createTime(now)
                .updateTime(now)
                .username("alice2")
                .displayName("Alice2")
                .build();

        assertEquals(u1, u2);
        assertEquals(u1.hashCode(), u2.hashCode());
    }

    @Test
    void different_class_same_id_should_not_be_equal() {
        Instant now = Instant.parse("2026-04-16T00:00:00Z");

        User user = User.builder()
                .id("same")
                .createTime(now)
                .updateTime(now)
                .username("alice")
                .displayName("Alice")
                .build();

        Role role = Role.builder()
                .id("same")
                .createTime(now)
                .updateTime(now)
                .name("ADMIN")
                .build();

        assertNotEquals(user, role);
    }

    @Test
    void hash_set_should_deduplicate_entities_by_id() {
        Instant now = Instant.parse("2026-04-16T00:00:00Z");

        Permission p1 = Permission.builder()
                .id("p_1")
                .createTime(now)
                .updateTime(now)
                .code("user:read")
                .description("read user")
                .build();

        Permission p2 = Permission.builder()
                .id("p_1")
                .createTime(now)
                .updateTime(now)
                .code("user:read")
                .description("read user again")
                .build();

        Set<Permission> set = new HashSet<>();
        assertTrue(set.add(p1));
        assertFalse(set.add(p2));
        assertEquals(1, set.size());
        assertTrue(set.contains(p2));
    }

    @Test
    void null_id_should_fail_fast() {
        assertThrows(NullPointerException.class, () -> User.builder()
                .id(null)
                .username("alice")
                .displayName("Alice")
                .build());
    }
}

