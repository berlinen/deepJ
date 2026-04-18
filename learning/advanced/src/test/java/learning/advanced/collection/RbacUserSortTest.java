package learning.advanced.collection;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("RbacUserSort")
class RbacUserSortTest {

    @Test
    void sorts_by_role_count_desc_then_create_time_then_username() {
        Instant t1 = Instant.parse("2026-01-01T00:00:00Z");
        Instant t2 = Instant.parse("2026-01-02T00:00:00Z");

        RbacUserSort.User u1 = new RbacUserSort.User("bob", 2, t2);
        RbacUserSort.User u2 = new RbacUserSort.User("alice", 2, t1);
        RbacUserSort.User u3 = new RbacUserSort.User("carol", 3, t1);

        List<RbacUserSort.User> sorted = RbacUserSort.sortUsers(List.of(u1, u2, u3));

        assertSame(u3, sorted.get(0));
        assertSame(u2, sorted.get(1));
        assertSame(u1, sorted.get(2));
    }
}
