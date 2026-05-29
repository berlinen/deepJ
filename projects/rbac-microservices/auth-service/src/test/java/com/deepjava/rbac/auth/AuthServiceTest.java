package com.deepjava.rbac.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.deepjava.rbac.auth.mapper.UserMapper;
import com.deepjava.rbac.common.BusinessException;
import com.deepjava.rbac.common.ErrorCode;
import com.deepjava.rbac.dto.LoginRequest;
import com.deepjava.rbac.dto.LoginResponse;
import com.deepjava.rbac.dto.RefreshRequest;
import com.deepjava.rbac.entity.SysUser;
import com.deepjava.rbac.auth.service.AuthService;
import com.deepjava.rbac.security.JwtUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * AuthService 单元测试 — Mock 所有外部依赖（DB、Redis、JWT）
 *
 * <p>测试要点：登录成功/失败、Token 刷新、退出登录、异常场景</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService 单元测试（微服务版）")
class AuthServiceTest {

    @Mock private UserMapper userMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtils jwtUtils;
    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private ValueOperations<String, Object> valueOperations;

    @InjectMocks private AuthService authService;

    private LoginRequest loginReq(String username, String password) {
        LoginRequest req = new LoginRequest();
        req.setUsername(username);
        req.setPassword(password);
        return req;
    }

    private RefreshRequest refreshReq(String refreshToken) {
        RefreshRequest req = new RefreshRequest();
        req.setRefreshToken(refreshToken);
        return req;
    }

    @Test
    @DisplayName("login_success - 用户名密码正确，返回 AccessToken + RefreshToken")
    void login_success() {
        // Arrange
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setPassword("hashed_pw");
        user.setStatus(1);

        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(user);
        when(passwordEncoder.matches("admin123", "hashed_pw")).thenReturn(true);
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(List.of("ROLE_ADMIN"));
        when(jwtUtils.generateAccessToken(eq(1L), eq("admin"), anyList())).thenReturn("access_token");
        when(jwtUtils.generateRefreshToken()).thenReturn("refresh_token");
        when(jwtUtils.getRefreshTokenExpire()).thenReturn(604800L);
        when(jwtUtils.getAccessTokenExpire()).thenReturn(900L);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        // Act
        LoginResponse response = authService.login(loginReq("admin", "admin123"));

        // Assert
        assertEquals("access_token", response.getAccessToken());
        assertEquals("refresh_token", response.getRefreshToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(900L, response.getExpiresIn());

        // 验证 Redis 写入了双向索引
        verify(valueOperations).set(eq("rbac:refresh_token:1"), eq("refresh_token"), anyLong(), any());
        verify(valueOperations).set(eq("rbac:refresh_token_lookup:refresh_token"), eq(1L), anyLong(), any());
    }

    @Test
    @DisplayName("login_invalidPassword - 密码错误，抛出 INVALID_CREDENTIALS")
    void login_invalidPassword() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setPassword("hashed_pw");
        user.setStatus(1);

        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(user);
        when(passwordEncoder.matches("wrong", "hashed_pw")).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login(loginReq("admin", "wrong")));
        assertEquals(ErrorCode.INVALID_CREDENTIALS.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("login_userNotFound - 用户不存在，抛出 INVALID_CREDENTIALS")
    void login_userNotFound() {
        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login(loginReq("nobody", "pass")));
        assertEquals(ErrorCode.INVALID_CREDENTIALS.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("login_userDisabled - 用户被禁用，抛出 USER_DISABLED")
    void login_userDisabled() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setPassword("hashed_pw");
        user.setStatus(0); // 禁用

        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(user);
        when(passwordEncoder.matches("admin123", "hashed_pw")).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login(loginReq("admin", "admin123")));
        assertEquals(ErrorCode.USER_DISABLED.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("refresh_success - RefreshToken 有效，返回新 Token")
    void refresh_success() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setStatus(1);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("rbac:refresh_token_lookup:old_rt")).thenReturn("1");
        when(valueOperations.get("rbac:refresh_token:1")).thenReturn("old_rt");
        when(userMapper.selectById(1L)).thenReturn(user);
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(List.of("ROLE_ADMIN"));
        when(jwtUtils.generateAccessToken(eq(1L), eq("admin"), anyList())).thenReturn("new_at");
        when(jwtUtils.generateRefreshToken()).thenReturn("new_rt");
        when(jwtUtils.getRefreshTokenExpire()).thenReturn(604800L);
        when(jwtUtils.getAccessTokenExpire()).thenReturn(900L);

        LoginResponse response = authService.refresh(refreshReq("old_rt"));

        assertEquals("new_at", response.getAccessToken());
        assertEquals("new_rt", response.getRefreshToken());
        // 验证旧的 lookup key 被删除
        verify(redisTemplate).delete("rbac:refresh_token_lookup:old_rt");
    }

    @Test
    @DisplayName("refresh_invalidToken - RefreshToken 不存在，抛出 UNAUTHORIZED")
    void refresh_invalidToken() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("rbac:refresh_token_lookup:invalid_rt")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.refresh(refreshReq("invalid_rt")));
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("logout_success - 退出登录，清除 Redis 中的 RefreshToken")
    void logout_success() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("rbac:refresh_token:1")).thenReturn("some_rt");

        authService.logout(1L);

        verify(redisTemplate).delete("rbac:refresh_token_lookup:some_rt");
        verify(redisTemplate).delete("rbac:refresh_token:1");
    }
}
