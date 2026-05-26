package com.deepjava.rbacsystem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.deepjava.rbacsystem.common.BusinessException;
import com.deepjava.rbacsystem.common.PageResult;
import com.deepjava.rbacsystem.dto.PageQuery;
import com.deepjava.rbacsystem.dto.RoleCreateRequest;
import com.deepjava.rbacsystem.dto.RoleVO;
import com.deepjava.rbacsystem.entity.SysRole;
import com.deepjava.rbacsystem.entity.SysRolePermission;
import com.deepjava.rbacsystem.entity.SysUserRole;
import com.deepjava.rbacsystem.mapper.RoleMapper;
import com.deepjava.rbacsystem.mapper.RolePermissionMapper;
import com.deepjava.rbacsystem.mapper.UserRoleMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * RoleService 单元测试 — 验证角色 CRUD、权限分配、级联删除的业务逻辑
 *
 * <h3>学习要点</h3>
 *
 * <p><b>1. 验证级联操作</b><br>
 * deleteRole 不仅删除角色本身，还要级联清理：角色-权限关联、用户-角色关联、刷新权限缓存。<br>
 * 用 verify 验证每个清理步骤都被正确调用。</p>
 *
 * <p><b>2. 验证缓存刷新</b><br>
 * assignPermissions 完成后必须刷新 PermissionCacheService 和 UserPermissionService，<br>
 * 否则动态鉴权无法感知权限变化。测试中用 verify 确认缓存刷新方法被调用。</p>
 *
 * <p><b>3. Mockito verify 的用法</b><br>
 * - verify(mock).method() — 验证方法被调用 1 次<br>
 * - verify(mock, times(N)).method() — 验证被调用 N 次<br>
 * - verify(mock, never()).method() — 验证从未被调用<br>
 * - verifyNoInteractions(mock) — 验证 mock 对象完全没有被调用</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("RoleService 单元测试")
class RoleServiceTest {

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private RolePermissionMapper rolePermissionMapper;

    @Mock
    private UserRoleMapper userRoleMapper;

    @Mock
    private UserPermissionService userPermissionService;

    @Mock
    private PermissionCacheService permissionCacheService;

    @InjectMocks
    private RoleService roleService;

    // ===================== 查询角色 =====================

    @Nested
    @DisplayName("getRole — 查询角色详情")
    class GetRoleTests {

        @Test
        @DisplayName("角色存在 → 返回 RoleVO，含权限编码列表")
        void getRole_found() {
            SysRole role = new SysRole();
            role.setId(1L);
            role.setRoleName("超级管理员");
            role.setRoleCode("ROLE_ADMIN");

            when(roleMapper.selectById(1L)).thenReturn(role);
            when(roleMapper.selectPermCodesByRoleId(1L))
                    .thenReturn(List.of("user:list", "user:create", "role:manage"));

            RoleVO vo = roleService.getRole(1L);

            assertNotNull(vo);
            assertEquals("ROLE_ADMIN", vo.getRoleCode());
            assertEquals(3, vo.getPermCodes().size());
        }

        @Test
        @DisplayName("角色不存在 → 抛出 BusinessException(ROLE_NOT_FOUND)")
        void getRole_notFound() {
            when(roleMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> roleService.getRole(999L));
            assertEquals(1004, ex.getCode());
        }
    }

    // ===================== 创建角色 =====================

    @Nested
    @DisplayName("createRole — 创建角色")
    class CreateRoleTests {

        @Test
        @DisplayName("创建成功 → 返回新角色 ID")
        void createRole_success() {
            when(roleMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
            when(roleMapper.insert(any(SysRole.class))).thenAnswer(invocation -> {
                SysRole r = invocation.getArgument(0);
                r.setId(5L);
                return 1;
            });

            RoleCreateRequest req = new RoleCreateRequest();
            req.setRoleName("运营人员");
            req.setRoleCode("ROLE_OPERATOR");
            req.setDescription("负责运营工作");

            Long id = roleService.createRole(req);
            assertEquals(5L, id);
            verify(roleMapper).insert(any(SysRole.class));
        }

        @Test
        @DisplayName("roleCode 已存在 → 抛出 BusinessException")
        void createRole_duplicateCode() {
            when(roleMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

            RoleCreateRequest req = new RoleCreateRequest();
            req.setRoleName("重复角色");
            req.setRoleCode("ROLE_ADMIN");

            assertThrows(BusinessException.class, () -> roleService.createRole(req));
            verify(roleMapper, never()).insert(any(SysRole.class));
        }
    }

    // ===================== 删除角色 =====================

    @Nested
    @DisplayName("deleteRole — 删除角色（级联清理）")
    class DeleteRoleTests {

        @Test
        @DisplayName("删除成功 → 级联清理关联表 + 刷新缓存")
        void deleteRole_success() {
            SysRole role = new SysRole();
            role.setId(1L);
            role.setRoleCode("ROLE_ADMIN");
            when(roleMapper.selectById(1L)).thenReturn(role);
            when(roleMapper.deleteById(anyLong())).thenReturn(1);
            when(rolePermissionMapper.delete(any(LambdaQueryWrapper.class))).thenReturn(3);
            when(userRoleMapper.delete(any(LambdaQueryWrapper.class))).thenReturn(2);

            assertDoesNotThrow(() -> roleService.deleteRole(1L));

            // 验证级联操作全部执行
            verify(roleMapper).deleteById(anyLong());                              // 1. 逻辑删除角色
            verify(rolePermissionMapper).delete(any(LambdaQueryWrapper.class));    // 2. 清理角色-权限关联
            verify(userRoleMapper).delete(any(LambdaQueryWrapper.class));          // 3. 清理用户-角色关联
            verify(userPermissionService).clearUserPermCache(null);                // 4. 清除所有用户权限缓存
            verify(permissionCacheService).refreshCache();                         // 5. 刷新 URL→权限映射
        }

        @Test
        @DisplayName("角色不存在 → 不执行任何级联操作")
        void deleteRole_notFound() {
            when(roleMapper.selectById(999L)).thenReturn(null);

            assertThrows(BusinessException.class, () -> roleService.deleteRole(999L));

            // 不应该有任何级联操作
            verify(roleMapper, never()).deleteById(anyLong());
            verifyNoInteractions(rolePermissionMapper);
            verifyNoInteractions(userRoleMapper);
        }
    }

    // ===================== 权限分配 =====================

    @Nested
    @DisplayName("assignPermissions — 分配权限")
    class AssignPermissionsTests {

        @Test
        @DisplayName("分配权限成功 → 先删后插 + 刷新缓存")
        void assignPermissions_success() {
            SysRole role = new SysRole();
            role.setId(1L);
            when(roleMapper.selectById(1L)).thenReturn(role);
            when(rolePermissionMapper.delete(any(LambdaQueryWrapper.class))).thenReturn(2);
            when(rolePermissionMapper.insert(any(SysRolePermission.class))).thenReturn(1);

            List<Long> permIds = List.of(1L, 2L, 3L);
            assertDoesNotThrow(() -> roleService.assignPermissions(1L, permIds));

            verify(rolePermissionMapper).delete(any(LambdaQueryWrapper.class));
            verify(rolePermissionMapper, times(3)).insert(any(SysRolePermission.class));
            // 关键验证：权限缓存必须刷新
            verify(permissionCacheService).refreshCache();
            verify(userPermissionService).clearUserPermCache(null);
        }

        @Test
        @DisplayName("空权限列表 → 只删除旧关联（清空权限）")
        void assignPermissions_clearAll() {
            SysRole role = new SysRole();
            role.setId(2L);
            when(roleMapper.selectById(2L)).thenReturn(role);
            when(rolePermissionMapper.delete(any(LambdaQueryWrapper.class))).thenReturn(3);

            assertDoesNotThrow(() -> roleService.assignPermissions(2L, List.of()));

            verify(rolePermissionMapper).delete(any(LambdaQueryWrapper.class));
            verify(rolePermissionMapper, never()).insert(any(SysRolePermission.class));
            verify(permissionCacheService).refreshCache();
        }

        @Test
        @DisplayName("角色不存在 → 不执行权限操作")
        void assignPermissions_roleNotFound() {
            when(roleMapper.selectById(999L)).thenReturn(null);

            assertThrows(BusinessException.class,
                    () -> roleService.assignPermissions(999L, List.of(1L)));

            verify(rolePermissionMapper, never()).delete(any(LambdaQueryWrapper.class));
            verify(rolePermissionMapper, never()).insert(any(SysRolePermission.class));
        }
    }

    // ===================== 分页查询 =====================

    @Nested
    @DisplayName("listRoles — 分页查询")
    class ListRolesTests {

        @Test
        @DisplayName("正常分页 → 返回 PageResult")
        void listRoles_success() {
            SysRole role = new SysRole();
            role.setId(1L);
            role.setRoleName("超级管理员");
            role.setRoleCode("ROLE_ADMIN");

            Page<SysRole> mockPage = new Page<>(1, 20);
            mockPage.setRecords(List.of(role));
            mockPage.setTotal(1);

            when(roleMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
                    .thenReturn(mockPage);
            when(roleMapper.selectPermCodesByRoleId(1L)).thenReturn(List.of("user:list"));

            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(20);

            PageResult<RoleVO> result = roleService.listRoles(query);

            assertNotNull(result);
            assertEquals(1, result.getTotal());
            assertEquals("ROLE_ADMIN", result.getList().get(0).getRoleCode());
        }
    }
}
