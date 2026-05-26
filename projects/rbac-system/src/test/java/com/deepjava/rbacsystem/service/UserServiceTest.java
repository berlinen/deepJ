package com.deepjava.rbacsystem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.deepjava.rbacsystem.common.BusinessException;
import com.deepjava.rbacsystem.common.PageResult;
import com.deepjava.rbacsystem.dto.PageQuery;
import com.deepjava.rbacsystem.dto.UserCreateRequest;
import com.deepjava.rbacsystem.dto.UserUpdateRequest;
import com.deepjava.rbacsystem.dto.UserVO;
import com.deepjava.rbacsystem.entity.SysUser;
import com.deepjava.rbacsystem.entity.SysUserRole;
import com.deepjava.rbacsystem.mapper.UserMapper;
import com.deepjava.rbacsystem.mapper.UserRoleMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

import java.io.Serializable;

/**
 * UserService 单元测试 — 用 Mockito 模拟 Mapper 层，专注测试 Service 业务逻辑
 *
 * <h3>学习要点</h3>
 *
 * <p><b>1. 单元测试 vs 集成测试</b><br>
 * - 单元测试：不启动 Spring 容器，用 @Mock 模拟依赖，速度极快（毫秒级）<br>
 * - 集成测试：@SpringBootTest 加载完整上下文，验证真实组件协作（秒级）<br>
 * 单元测试关注"逻辑对不对"，集成测试关注"组件协作对不对"。</p>
 *
 * <p><b>2. Mockito 核心注解</b><br>
 * - @Mock：创建模拟对象（Mapper、PasswordEncoder 等）<br>
 * - @InjectMocks：自动把 @Mock 对象注入到目标类（UserService）<br>
 * - @ExtendWith(MockitoExtension.class)：JUnit 5 启用 Mockito<br>
 * - when(...).thenReturn(...)：定义模拟行为<br>
 * - verify(...)：验证方法是否被调用</p>
 *
 * <p><b>3. Mock BaseMapper 的注意事项</b><br>
 * BaseMapper 的 selectById / selectOne / insert 等方法都是接口方法，<br>
 * Mockito 可以直接 mock 接口，不需要真实数据库。<br>
 * 但 LambdaQueryWrapper 参数用 any() 匹配，因为 Wrapper 对象无法精确比较。</p>
 *
 * <p><b>4. 面试追问：什么时候用 Mock，什么时候用真实对象？</b><br>
 * - Mock 外部依赖：数据库、Redis、HTTP 调用（不可控或慢）<br>
 * - 用真实对象：纯 Java 工具类、DTO、枚举（可控且快）<br>
 * - 原则：只 Mock 你不拥有代码的依赖</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserService 单元测试")
class UserServiceTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private UserRoleMapper userRoleMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserPermissionService userPermissionService;

    @InjectMocks
    private UserService userService;

    // ===================== 查询用户 =====================

    @Nested
    @DisplayName("getUser — 查询单个用户")
    class GetUserTests {

        @Test
        @DisplayName("用户存在 → 返回 UserVO，包含角色列表")
        void getUser_found() {
            // 准备：模拟 Mapper 返回用户
            SysUser user = new SysUser();
            user.setId(1L);
            user.setUsername("admin");
            user.setNickname("管理员");
            user.setStatus(1);

            when(userMapper.selectById(1L)).thenReturn(user);
            when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(List.of("ROLE_ADMIN"));

            // 执行
            UserVO vo = userService.getUser(1L);

            // 验证
            assertNotNull(vo);
            assertEquals("admin", vo.getUsername());
            assertEquals("管理员", vo.getNickname());
            assertEquals(1, vo.getRoles().size());
            assertEquals("ROLE_ADMIN", vo.getRoles().get(0));

            // 验证 Mapper 被调用了
            verify(userMapper).selectById(1L);
            verify(userMapper).selectRoleCodesByUserId(1L);
        }

        @Test
        @DisplayName("用户不存在 → 抛出 BusinessException(USER_NOT_FOUND)")
        void getUser_notFound() {
            when(userMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> userService.getUser(999L));
            assertEquals(1001, ex.getCode());
        }
    }

    // ===================== 创建用户 =====================

    @Nested
    @DisplayName("createUser — 创建用户")
    class CreateUserTests {

        @Test
        @DisplayName("创建成功 → 密码被 BCrypt 加密，返回新用户 ID")
        void createUser_success() {
            // 用户名不存在（selectCount 返回 0）
            when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
            // 密码加密
            when(passwordEncoder.encode("password123")).thenReturn("$2a$10$hashed");
            // insert 后自增 ID = 10
            when(userMapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
                SysUser u = invocation.getArgument(0);
                u.setId(10L); // 模拟数据库自增 ID
                return 1;
            });

            UserCreateRequest req = new UserCreateRequest();
            req.setUsername("newuser");
            req.setPassword("password123");
            req.setNickname("新用户");

            Long newId = userService.createUser(req);

            assertEquals(10L, newId);
            // 验证密码被加密存储（不是明文）
            verify(passwordEncoder).encode("password123");
            verify(userMapper).insert(any(SysUser.class));
        }

        @Test
        @DisplayName("用户名重复 → 抛出 BusinessException(USERNAME_EXISTS)")
        void createUser_duplicateUsername() {
            when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

            UserCreateRequest req = new UserCreateRequest();
            req.setUsername("admin");
            req.setPassword("password123");

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> userService.createUser(req));
            assertEquals(1003, ex.getCode());

            // 用户名重复时，不应该调用 insert
            verify(userMapper, never()).insert(any(SysUser.class));
        }
    }

    // ===================== 更新用户 =====================

    @Nested
    @DisplayName("updateUser — 更新用户")
    class UpdateUserTests {

        @Test
        @DisplayName("更新成功 → updateById 被调用")
        void updateUser_success() {
            SysUser existing = new SysUser();
            existing.setId(1L);
            existing.setUsername("admin");
            when(userMapper.selectById(1L)).thenReturn(existing);
            when(userMapper.updateById(any(SysUser.class))).thenReturn(1);

            UserUpdateRequest req = new UserUpdateRequest();
            req.setNickname("新昵称");

            assertDoesNotThrow(() -> userService.updateUser(1L, req));
            verify(userMapper).updateById(any(SysUser.class));
        }

        @Test
        @DisplayName("用户不存在 → 抛出 BusinessException(USER_NOT_FOUND)")
        void updateUser_notFound() {
            when(userMapper.selectById(999L)).thenReturn(null);

            UserUpdateRequest req = new UserUpdateRequest();
            req.setNickname("尝试更新");

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> userService.updateUser(999L, req));
            assertEquals(1001, ex.getCode());
            verify(userMapper, never()).updateById(any(SysUser.class));
        }
    }

    // ===================== 删除用户 =====================

    @Nested
    @DisplayName("deleteUser — 逻辑删除用户")
    class DeleteUserTests {

        @Test
        @DisplayName("删除成功 → 同时清除权限缓存")
        void deleteUser_success() {
            SysUser existing = new SysUser();
            existing.setId(1L);
            when(userMapper.selectById(1L)).thenReturn(existing);
            when(userMapper.deleteById(anyLong())).thenReturn(1);

            assertDoesNotThrow(() -> userService.deleteUser(1L));

            // 验证：逻辑删除被调用
            verify(userMapper).deleteById(anyLong());
            // 验证：权限缓存被清除（关键！防止已删用户的 Token 继续有效）
            verify(userPermissionService).clearUserPermCache(1L);
        }

        @Test
        @DisplayName("用户不存在 → 抛出 BusinessException")
        void deleteUser_notFound() {
            when(userMapper.selectById(999L)).thenReturn(null);

            assertThrows(BusinessException.class, () -> userService.deleteUser(999L));
            verify(userMapper, never()).deleteById(anyLong());
        }
    }

    // ===================== 角色分配 =====================

    @Nested
    @DisplayName("assignRoles — 分配角色")
    class AssignRolesTests {

        @Test
        @DisplayName("分配角色成功 → 先删旧关联，再插新关联，最后清缓存")
        void assignRoles_success() {
            SysUser existing = new SysUser();
            existing.setId(1L);
            when(userMapper.selectById(1L)).thenReturn(existing);
            when(userRoleMapper.delete(any(LambdaQueryWrapper.class))).thenReturn(2); // 删了 2 条旧关联
            when(userRoleMapper.insert(any(SysUserRole.class))).thenReturn(1);

            List<Long> roleIds = List.of(1L, 2L);
            assertDoesNotThrow(() -> userService.assignRoles(1L, roleIds));

            // 验证调用顺序：先删后插
            verify(userRoleMapper).delete(any(LambdaQueryWrapper.class));
            verify(userRoleMapper, times(2)).insert(any(SysUserRole.class)); // 2 个角色，插入 2 次
            // 验证缓存清除
            verify(userPermissionService).clearUserPermCache(1L);
        }

        @Test
        @DisplayName("空角色列表 → 只删除旧关联，不插入新关联")
        void assignRoles_emptyList() {
            SysUser existing = new SysUser();
            existing.setId(1L);
            when(userMapper.selectById(1L)).thenReturn(existing);
            when(userRoleMapper.delete(any(LambdaQueryWrapper.class))).thenReturn(1);

            assertDoesNotThrow(() -> userService.assignRoles(1L, List.of()));

            verify(userRoleMapper).delete(any(LambdaQueryWrapper.class));
            verify(userRoleMapper, never()).insert(any(SysUserRole.class));
            verify(userPermissionService).clearUserPermCache(1L);
        }

        @Test
        @DisplayName("用户不存在 → 抛出 BusinessException")
        void assignRoles_userNotFound() {
            when(userMapper.selectById(999L)).thenReturn(null);

            assertThrows(BusinessException.class,
                    () -> userService.assignRoles(999L, List.of(1L)));
            // 不应该执行任何关联操作
            verify(userRoleMapper, never()).delete(any(LambdaQueryWrapper.class));
            verify(userRoleMapper, never()).insert(any(SysUserRole.class));
        }
    }

    // ===================== 分页查询 =====================

    @Nested
    @DisplayName("listUsers — 分页查询")
    class ListUsersTests {

        @Test
        @DisplayName("正常分页 → 返回 PageResult，Entity 转 VO")
        void listUsers_success() {
            // 构造 Mock 分页结果
            SysUser user = new SysUser();
            user.setId(1L);
            user.setUsername("admin");
            user.setStatus(1);

            Page<SysUser> mockPage = new Page<>(1, 20);
            mockPage.setRecords(List.of(user));
            mockPage.setTotal(1);

            when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
                    .thenReturn(mockPage);
            when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(List.of("ROLE_ADMIN"));

            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(20);

            PageResult<UserVO> result = userService.listUsers(query);

            assertNotNull(result);
            assertEquals(1, result.getTotal());
            assertEquals(1, result.getList().size());
            assertEquals("admin", result.getList().get(0).getUsername());
        }
    }
}
