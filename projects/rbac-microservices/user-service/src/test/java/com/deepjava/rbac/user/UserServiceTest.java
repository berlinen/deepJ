package com.deepjava.rbac.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.deepjava.rbac.common.BusinessException;
import com.deepjava.rbac.common.ErrorCode;
import com.deepjava.rbac.dto.UserCreateRequest;
import com.deepjava.rbac.dto.UserUpdateRequest;
import com.deepjava.rbac.entity.SysUser;
import com.deepjava.rbac.entity.SysUserRole;
import com.deepjava.rbac.user.mapper.UserMapper;
import com.deepjava.rbac.user.mapper.UserRoleMapper;
import com.deepjava.rbac.user.service.UserPermissionService;
import com.deepjava.rbac.user.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * UserService 单元测试 — 微服务版本
 *
 * <p>与单体版测试逻辑相同，只是包名和依赖路径不同。<br>
 * 测试要点：用户 CRUD + 角色分配 + 缓存清除验证</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserService 单元测试（微服务版）")
class UserServiceTest {

    @Mock private UserMapper userMapper;
    @Mock private UserRoleMapper userRoleMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private UserPermissionService userPermissionService;

    @InjectMocks private UserService userService;

    private UserCreateRequest createReq(String username) {
        UserCreateRequest req = new UserCreateRequest();
        req.setUsername(username);
        req.setPassword("password123");
        req.setNickname("Test User");
        req.setEmail("test@test.com");
        return req;
    }

    @Test
    @DisplayName("createUser_success - 用户名不重复，创建成功")
    void createUser_success() {
        when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(userMapper.insert(any(SysUser.class))).thenAnswer(inv -> {
            SysUser u = inv.getArgument(0);
            u.setId(10L);
            return 1;
        });

        Long id = userService.createUser(createReq("newuser"));
        assertEquals(10L, id);
        verify(userMapper).insert(any(SysUser.class));
    }

    @Test
    @DisplayName("createUser_duplicate - 用户名已存在，抛出 USERNAME_EXISTS")
    void createUser_duplicate() {
        when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> userService.createUser(createReq("admin")));
        assertEquals(ErrorCode.USERNAME_EXISTS.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("getUser_found - 用户存在，返回 VO")
    void getUser_found() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setNickname("管理员");

        when(userMapper.selectById(1L)).thenReturn(user);
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(List.of("ROLE_ADMIN"));

        var vo = userService.getUser(1L);
        assertEquals("admin", vo.getUsername());
        assertEquals(List.of("ROLE_ADMIN"), vo.getRoles());
    }

    @Test
    @DisplayName("getUser_notFound - 用户不存在，抛出 USER_NOT_FOUND")
    void getUser_notFound() {
        when(userMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> userService.getUser(99L));
        assertEquals(ErrorCode.USER_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("deleteUser_success - 删除用户并清除权限缓存")
    void deleteUser_success() {
        SysUser existing = new SysUser();
        existing.setId(1L);
        when(userMapper.selectById(1L)).thenReturn(existing);
        when(userMapper.deleteById(anyLong())).thenReturn(1);

        assertDoesNotThrow(() -> userService.deleteUser(1L));
        verify(userMapper).deleteById(anyLong());
        verify(userPermissionService).clearUserPermCache(1L);
    }

    @Test
    @DisplayName("deleteUser_notFound - 用户不存在，抛出 USER_NOT_FOUND")
    void deleteUser_notFound() {
        when(userMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> userService.deleteUser(99L));
        assertEquals(ErrorCode.USER_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("assignRoles_success - 角色分配后清除权限缓存")
    void assignRoles_success() {
        SysUser existing = new SysUser();
        existing.setId(1L);
        when(userMapper.selectById(1L)).thenReturn(existing);

        userService.assignRoles(1L, List.of(1L, 2L));

        verify(userRoleMapper).delete(any(LambdaQueryWrapper.class));
        verify(userRoleMapper, times(2)).insert(any(SysUserRole.class));
        verify(userPermissionService).clearUserPermCache(1L);
    }

    @Test
    @DisplayName("assignRoles_empty - 空列表清空所有角色")
    void assignRoles_empty() {
        SysUser existing = new SysUser();
        existing.setId(1L);
        when(userMapper.selectById(1L)).thenReturn(existing);

        userService.assignRoles(1L, List.of());

        verify(userRoleMapper).delete(any(LambdaQueryWrapper.class));
        verify(userRoleMapper, never()).insert(any(SysUserRole.class));
        verify(userPermissionService).clearUserPermCache(1L);
    }

    @Test
    @DisplayName("updateUser_success - 局部更新成功")
    void updateUser_success() {
        SysUser existing = new SysUser();
        existing.setId(1L);
        when(userMapper.selectById(1L)).thenReturn(existing);
        when(userMapper.updateById(any(SysUser.class))).thenReturn(1);

        UserUpdateRequest req = new UserUpdateRequest();
        req.setNickname("新昵称");

        assertDoesNotThrow(() -> userService.updateUser(1L, req));
        verify(userMapper).updateById(any(SysUser.class));
    }
}
