package com.deepjava.rbac.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.deepjava.rbac.auth.mapper.UserMapper;
import com.deepjava.rbac.common.BusinessException;
import com.deepjava.rbac.common.ErrorCode;
import com.deepjava.rbac.dto.LoginRequest;
import com.deepjava.rbac.dto.LoginResponse;
import com.deepjava.rbac.dto.RefreshRequest;
import com.deepjava.rbac.entity.SysUser;
import com.deepjava.rbac.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 认证服务 — 登录、刷新 Token、退出的业务逻辑
 *
 * <p>微服务改造要点：<br>
 * - 与单体版几乎相同，只是包名从 com.deepjava.rbacsystem 改为 com.deepjava.rbac.auth<br>
 * - Refresh Token 双向索引存 Redis（正向 userId→token + 反向 token→userId）<br>
 * - 登录时查本地 H2 的用户表（开发环境各服务共享同一份 schema.sql + data.sql）</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String RT_PREFIX = "rbac:refresh_token:";
    private static final String RT_LOOKUP_PREFIX = "rbac:refresh_token_lookup:";

    public LoginResponse login(LoginRequest request) {
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.getUsername())
        );
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }

        List<String> roles = userMapper.selectRoleCodesByUserId(user.getId());
        String accessToken = jwtUtils.generateAccessToken(user.getId(), user.getUsername(), roles);
        String refreshToken = jwtUtils.generateRefreshToken();
        saveRefreshToken(user.getId(), refreshToken);

        log.info("用户登录成功: userId={}, username={}", user.getId(), user.getUsername());
        return new LoginResponse(accessToken, refreshToken, "Bearer", jwtUtils.getAccessTokenExpire());
    }

    public LoginResponse refresh(RefreshRequest request) {
        String refreshToken = request.getRefreshToken();
        Object userIdObj = redisTemplate.opsForValue().get(RT_LOOKUP_PREFIX + refreshToken);
        if (userIdObj == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        Long userId = Long.valueOf(userIdObj.toString());

        Object storedToken = redisTemplate.opsForValue().get(RT_PREFIX + userId);
        if (storedToken == null || !refreshToken.equals(storedToken.toString())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        SysUser user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != 1) {
            removeRefreshToken(userId);
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }

        List<String> roles = userMapper.selectRoleCodesByUserId(userId);
        String newAccessToken = jwtUtils.generateAccessToken(user.getId(), user.getUsername(), roles);
        String newRefreshToken = jwtUtils.generateRefreshToken();

        redisTemplate.delete(RT_LOOKUP_PREFIX + refreshToken);
        saveRefreshToken(userId, newRefreshToken);

        log.info("Token 刷新成功: userId={}", userId);
        return new LoginResponse(newAccessToken, newRefreshToken, "Bearer", jwtUtils.getAccessTokenExpire());
    }

    public void logout(Long userId) {
        removeRefreshToken(userId);
        log.info("用户退出登录: userId={}", userId);
    }

    private void saveRefreshToken(Long userId, String refreshToken) {
        long ttlSeconds = jwtUtils.getRefreshTokenExpire();
        redisTemplate.opsForValue().set(RT_PREFIX + userId, refreshToken, ttlSeconds, TimeUnit.SECONDS);
        redisTemplate.opsForValue().set(RT_LOOKUP_PREFIX + refreshToken, userId, ttlSeconds, TimeUnit.SECONDS);
    }

    private void removeRefreshToken(Long userId) {
        Object oldToken = redisTemplate.opsForValue().get(RT_PREFIX + userId);
        if (oldToken != null) {
            redisTemplate.delete(RT_LOOKUP_PREFIX + oldToken);
        }
        redisTemplate.delete(RT_PREFIX + userId);
    }
}
