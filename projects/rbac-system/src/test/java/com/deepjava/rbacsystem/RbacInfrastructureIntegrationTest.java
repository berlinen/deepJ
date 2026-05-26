package com.deepjava.rbacsystem;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.deepjava.rbacsystem.entity.SysPermission;
import com.deepjava.rbacsystem.entity.SysRole;
import com.deepjava.rbacsystem.entity.SysUser;
import com.deepjava.rbacsystem.entity.SysUserRole;
import com.deepjava.rbacsystem.mapper.PermissionMapper;
import com.deepjava.rbacsystem.mapper.RoleMapper;
import com.deepjava.rbacsystem.mapper.UserMapper;
import com.deepjava.rbacsystem.mapper.UserRoleMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RBAC 模块一集成测试 — 验证数据库初始化、实体 CRUD、关联查询
 *
 * <h3>学习要点</h3>
 * <p><b>1. 为什么叫“集成测试”而不是“单元测试”？</b><br>
 * 单元测试只测一个类，不需要 Spring 容器或数据库。<br>
 * 本测试启动完整 Spring Boot 应用（@SpringBootTest），连接 H2 数据库，<br>
 * 验证的是多个组件协作后的真实行为，所以是集成测试。</p>
 *
 * <p><b>2. 关键注解解释</b><br>
 * - {@code @SpringBootTest}：启动整个 Spring Boot 应用上下文<br>
 * - {@code @ActiveProfiles("dev")}：使用 application-dev.yml 配置（H2 数据库）<br>
 * - {@code @Transactional}：每个测试方法执行后自动回滚事务，<br>
 *   保证测试之间数据互不干扰，种子数据始终干净<br>
 * - {@code @Nested}：JUnit 5 内嵌测试类，逻辑分组，让测试报告更清晰<br>
 * - {@code @DisplayName}：测试报告中的中文描述，方便阅读</p>
 *
 * <p><b>3. 测试分层思路</b><br>
 * 按功能分组：<br>
 * - SeedDataTests：验证初始化数据是否正确入库（schema.sql + data.sql）<br>
 * - CrudTests：验证 BaseMapper 提供的增删改查和分页功能<br>
 * - AssociationTests：验证多表关联查询（RBAC 链路的核心）<br>
 * 企业实践：先写测试再写代码（TDD），测试要覆盖正常路径 + 异常路径。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc   // 与 AuthControllerTest 共享同一 Spring 上下文，避免 H2 内存库 data.sql 主键冲突
@ActiveProfiles("dev")
@Transactional
class RbacInfrastructureIntegrationTest {

    @Autowired private UserMapper userMapper;
    @Autowired private RoleMapper roleMapper;
    @Autowired private PermissionMapper permissionMapper;
    @Autowired private UserRoleMapper userRoleMapper;
    @Autowired private PasswordEncoder passwordEncoder;

    // ========== 种子数据验证 ==========
    // 种子数据：项目启动时由 data.sql 插入的基础数据（admin 用户、默认角色、默认权限）
    // 验证种子数据是为了确保后续测试依赖的基础数据确实存在

    @Nested
    @DisplayName("种子数据验证")
    class SeedDataTests {

        @Test
        @DisplayName("种子用户 admin 存在且密码可验证")
        void seedUser_adminExists() {
            SysUser admin = userMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "admin"));
            assertNotNull(admin, "admin 用户应存在");
            assertEquals("管理员", admin.getNickname());
            assertEquals("admin@deepjava.com", admin.getEmail());
            assertEquals(1, admin.getStatus());
            assertEquals(0, admin.getIsDeleted());
            assertTrue(passwordEncoder.matches("admin123", admin.getPassword()),
                    "admin 密码应匹配 'admin123'");
        }

        @Test
        @DisplayName("BCrypt 加密 + 校验闭环")
        void bcryptEncodeAndMatch() {
            String raw = "testPassword123";
            String encoded = passwordEncoder.encode(raw);
            assertTrue(passwordEncoder.matches(raw, encoded), "同密码应匹配");
            assertFalse(passwordEncoder.matches("wrong", encoded), "错误密码不应匹配");
        }

        @Test
        @DisplayName("种子用户 zhangsan 存在")
        void seedUser_zhangsanExists() {
            SysUser zhangsan = userMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "zhangsan"));
            assertNotNull(zhangsan);
            assertEquals("张三", zhangsan.getNickname());
        }

        @Test
        @DisplayName("种子角色 ROLE_ADMIN / ROLE_USER 存在")
        void seedRoles_exist() {
            List<SysRole> roles = roleMapper.selectList(null);
            assertEquals(2, roles.size());
        }

        @Test
        @DisplayName("种子权限 5 条")
        void seedPermissions_exist() {
            List<SysPermission> perms = permissionMapper.selectList(null);
            assertEquals(5, perms.size());
        }
    }

    // ========== BaseMapper CRUD ==========
    // BaseMapper：MP 提供的通用 CRUD 方法，无需手写 SQL
    // 这组测试验证 BaseMapper 的核心方法是否正常工作

    @Nested
    @DisplayName("BaseMapper CRUD")
    class CrudTests {

        @Test
        @DisplayName("插入新用户并查询")
        void insertAndSelect() {
            SysUser user = new SysUser();
            user.setUsername("newuser");
            user.setPassword(passwordEncoder.encode("test123"));
            user.setNickname("新用户");
            user.setEmail("new@deepjava.com");
            user.setStatus(1);

            int rows = userMapper.insert(user);
            assertEquals(1, rows);
            assertNotNull(user.getId(), "插入后应回填 ID");

            SysUser found = userMapper.selectById(user.getId());
            assertNotNull(found);
            assertEquals("newuser", found.getUsername());
        }

        @Test
        @DisplayName("更新用户昵称")
        void updateUser() {
            SysUser admin = userMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "admin"));
            admin.setNickname("超级管理员");
            int rows = userMapper.updateById(admin);
            assertEquals(1, rows);

            SysUser updated = userMapper.selectById(admin.getId());
            assertEquals("超级管理员", updated.getNickname());
        }

        @Test
        @DisplayName("逻辑删除 — deleteById 实际执行 UPDATE is_deleted=1")
        void logicalDelete() {
            SysUser zhangsan = userMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "zhangsan"));
            int rows = userMapper.deleteById(zhangsan.getId());
            assertEquals(1, rows);

            // selectById 过滤已逻辑删除的记录
            assertNull(userMapper.selectById(zhangsan.getId()));
        }

        @Test
        @DisplayName("分页查询用户")
        void paginationQuery() {
            Page<SysUser> page = new Page<>(1, 10);
            Page<SysUser> result = userMapper.selectPage(page, null);
            assertFalse(result.getRecords().isEmpty());
            assertTrue(result.getTotal() >= 2, "种子数据至少 2 条");
        }
    }

    // ========== 关联查询 ==========
    // 关联查询是 RBAC 的核心：用户 → 角色 → 权限
    // 这组测试验证 UserMapper 中自定义的 @Select 多表联查

    @Nested
    @DisplayName("多表关联查询")
    class AssociationTests {

        @Test
        @DisplayName("admin 拥有 ROLE_ADMIN 角色")
        void adminHasAdminRole() {
            SysUser admin = userMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "admin"));
            List<String> roleCodes = userMapper.selectRoleCodesByUserId(admin.getId());
            assertTrue(roleCodes.contains("ROLE_ADMIN"));
        }

        @Test
        @DisplayName("admin 拥有全部权限")
        void adminHasAllPermissions() {
            SysUser admin = userMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "admin"));
            List<String> permCodes = userMapper.selectPermCodesByUserId(admin.getId());
            assertTrue(permCodes.contains("user:list"));
            assertTrue(permCodes.contains("user:create"));
            assertTrue(permCodes.contains("role:manage"));
        }

        @Test
        @DisplayName("zhangsan 只有 ROLE_USER 角色")
        void zhangsanHasUserRole() {
            SysUser zhangsan = userMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "zhangsan"));
            List<String> roleCodes = userMapper.selectRoleCodesByUserId(zhangsan.getId());
            assertEquals(1, roleCodes.size());
            assertTrue(roleCodes.contains("ROLE_USER"));
        }

        @Test
        @DisplayName("给用户分配新角色")
        void assignRole() {
            SysUser zhangsan = userMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "zhangsan"));
            // 给 zhangsan 分配 ROLE_ADMIN
            SysRole adminRole = roleMapper.selectOne(
                    new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, "ROLE_ADMIN"));
            userRoleMapper.insert(new SysUserRole(zhangsan.getId(), adminRole.getId()));

            List<String> roles = userMapper.selectRoleCodesByUserId(zhangsan.getId());
            assertEquals(2, roles.size());
            assertTrue(roles.contains("ROLE_ADMIN"));
        }
    }

    // ========== 上下文加载 ==========
    // 验证 Spring 上下文和所有 Bean 都能正常注入
    // 这是集成测试的"冒烟测试"，如果 Bean 注入失败，后续测试全废

    @Test
    @DisplayName("Spring 上下文正常加载")
    void contextLoads() {
        assertNotNull(userMapper);
        assertNotNull(roleMapper);
        assertNotNull(permissionMapper);
        assertNotNull(passwordEncoder);
    }
}
