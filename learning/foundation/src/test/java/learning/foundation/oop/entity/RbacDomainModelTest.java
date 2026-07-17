package learning.foundation.oop.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("RBAC 领域模型：组合关系、Builder 与不变式")
class RbacDomainModelTest {

    @Test
    void builder_should_default_time_fields_and_empty_relations() {
        User user = User.builder()
                .id("u_100")
                .username("alice")
                .displayName("Alice")
                .build();

        assertNotNull(user.getCreateTime());
        assertEquals(user.getCreateTime(), user.getUpdateTime());
        assertTrue(user.getRoles().isEmpty());
    }

    @Test
    void user_should_resolve_roles_and_permissions_through_composition() {
        Permission readUser = Permission.builder()
                .id("p_read_user")
                .code("user:read")
                .description("Read user")
                .build();
        Permission deleteUser = Permission.builder()
                .id("p_delete_user")
                .code("user:delete")
                .description("Delete user")
                .build();
        Role admin = Role.builder()
                .id("r_admin")
                .name("ADMIN")
                .addPermission(readUser)
                .addPermission(deleteUser)
                .build();
        User alice = User.builder()
                .id("u_alice")
                .username("alice")
                .displayName("Alice")
                .addRole(admin)
                .build();

        assertTrue(alice.hasRole("ADMIN"));
        assertTrue(alice.hasPermission("user:read"));
        assertTrue(alice.hasPermission("user:delete"));
        assertFalse(alice.hasRole("AUDITOR"));
        assertFalse(alice.hasPermission("order:pay"));
    }

    @Test
    void builder_should_make_defensive_copy_and_expose_immutable_relations() {
        Permission readUser = Permission.builder()
                .id("p_read")
                .code("user:read")
                .description("Read user")
                .build();
        Set<Permission> permissionSource = new LinkedHashSet<>();
        permissionSource.add(readUser);

        Role role = Role.builder()
                .id("r_reader")
                .name("READER")
                .permissions(permissionSource)
                .build();

        permissionSource.clear();

        Set<Role> roleSource = new LinkedHashSet<>();
        roleSource.add(role);

        User user = User.builder()
                .id("u_reader")
                .username("reader")
                .displayName("Reader")
                .roles(roleSource)
                .build();

        roleSource.clear();

        assertEquals(1, role.getPermissions().size());
        assertEquals(1, user.getRoles().size());
        assertThrows(UnsupportedOperationException.class, () -> role.getPermissions().add(readUser));
        assertThrows(UnsupportedOperationException.class, () -> user.getRoles().add(role));
    }

    @Test
    void relations_should_deduplicate_by_business_id() {
        Permission first = Permission.builder()
                .id("p_same")
                .code("user:read")
                .description("Read user")
                .build();
        Permission second = Permission.builder()
                .id("p_same")
                .code("user:read")
                .description("Read user duplicate")
                .build();

        Role role = Role.builder()
                .id("r_same")
                .name("AUDITOR")
                .addPermission(first)
                .addPermission(second)
                .build();

        assertEquals(1, role.getPermissions().size());
    }

    @Test
    void blank_text_fields_should_fail_fast() {
        assertThrows(IllegalArgumentException.class, () -> User.builder()
                .id(" ")
                .username("alice")
                .displayName("Alice")
                .build());
        assertThrows(IllegalArgumentException.class, () -> User.builder()
                .id("u_blank")
                .username(" ")
                .displayName("Alice")
                .build());
        assertThrows(IllegalArgumentException.class, () -> Role.builder()
                .id("r_blank")
                .name(" ")
                .build());
        assertThrows(IllegalArgumentException.class, () -> Permission.builder()
                .id("p_blank")
                .code(" ")
                .description("Read user")
                .build());
    }
}
