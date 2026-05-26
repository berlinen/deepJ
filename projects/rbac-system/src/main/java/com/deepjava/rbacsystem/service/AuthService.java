package com.deepjava.rbacsystem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.deepjava.rbacsystem.common.BusinessException;
import com.deepjava.rbacsystem.common.ErrorCode;
import com.deepjava.rbacsystem.dto.LoginRequest;
import com.deepjava.rbacsystem.dto.LoginResponse;
import com.deepjava.rbacsystem.dto.RefreshRequest;
import com.deepjava.rbacsystem.entity.SysUser;
import com.deepjava.rbacsystem.mapper.UserMapper;
import com.deepjava.rbacsystem.security.JwtUtils;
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
 * <h3>学习要点：JWT + Redis 双 Token 实战</h3>
 *
 * <p><b>1. 登录流程（5 步）</b><br>
 * 1) 查用户 → 2) 验密码 → 3) 检查状态 → 4) 查角色 → 5) 生成双 Token<br>
 * 面试追问：为什么不在 Token 里放密码？→ JWT Payload 是 Base64 编码（非加密），
 * 任何人都能解码看到内容，所以只能放 userId/username 等非敏感信息。</p>
 *
 * <p><b>2. Refresh Token 存储 — Redis 双向索引</b><br>
 * <ul>
 *   <li>{@code rbac:refresh_token:{userId} → refreshToken}（正向：userId→token）</li>
 *   <li>{@code rbac:refresh_token_lookup:{token} → userId}（反向：token→userId）</li>
 * </ul>
 * 为什么需要反向索引？→ 刷新时客户端只传 refreshToken，需要反查 userId。<br>
 * 没有反向索引只能遍历所有 key（O(n)），有了就是 O(1) 直接定位。<br>
 * 面试追问：Redis Hash 可以替代两个 String key → 但 String 的 TTL 管理更简单。</p>
 *
 * <p><b>3. Redis TTL 与 Token 有效期绑定</b><br>
 * - Refresh Token 的 Redis TTL = JWT 配置的 refresh-token-expire<br>
 * - Redis key 过期自动删除，不需要额外的定时清理<br>
 * - 退出登录主动 DEL key，立即失效</p>
 *
 * <p><b>4. Token 黑名单（可选）</b><br>
 * JWT 签发后无法撤回。如果需要"踢人下线"或"强制登出"：<br>
 * - 维护一个 Access Token 黑名单（存 Redis，TTL = Token 剩余有效期）<br>
 * - JwtFilter 每次校验时先查黑名单 → 命中则拒绝<br>
 * - 本项目暂未实现（退出后 Access Token 最多 15 分钟自动失效）</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final RedisTemplate<String, Object> redisTemplate;

    /** Redis Key 前缀：userId → refreshToken */
    private static final String RT_PREFIX = "rbac:refresh_token:";

    /** Redis Key 前缀：refreshToken → userId（反向索引） */
    private static final String RT_LOOKUP_PREFIX = "rbac:refresh_token_lookup:";

    /**
     * 登录 — 验证用户名密码，返回双 Token
     *
     * @param request 登录请求（username + password）
     * @return 登录响应（accessToken + refreshToken + tokenType + expiresIn）
     */
    public LoginResponse login(LoginRequest request) {
        // 1. 查用户
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.getUsername())
        );

        // 2. 验证用户名 + 密码（统一错误信息，防止用户名枚举攻击）
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        // 3. 检查账号状态
        if (user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }

        // 4. 查角色（用于写入 Token 和构建 GrantedAuthority）
        List<String> roles = userMapper.selectRoleCodesByUserId(user.getId());

        // 5. 生成双 Token
        String accessToken = jwtUtils.generateAccessToken(user.getId(), user.getUsername(), roles);
        String refreshToken = jwtUtils.generateRefreshToken();

        // 6. 存储 Refresh Token 到 Redis（双向索引 + TTL）
        saveRefreshToken(user.getId(), refreshToken);

        log.info("用户登录成功: userId={}, username={}", user.getId(), user.getUsername());

        return new LoginResponse(accessToken, refreshToken, "Bearer", jwtUtils.getAccessTokenExpire());
    }

    /**
     * 刷新 Token — 用 Refresh Token 换新的 Access Token
     *
     * <p>Redis 双向索引查找流程（O(1)）：<br>
     * 1. 用 {@code rbac:refresh_token_lookup:{token}} 反查 userId<br>
     * 2. 用 {@code rbac:refresh_token:{userId}} 正查 token，确认匹配<br>
     * 3. 查用户状态和角色<br>
     * 4. 生成新双 Token，更新 Redis</p>
     *
     * <p>为什么刷新时双 Token 都更新？→ 防止 Refresh Token 重放攻击。<br>
     * 如果只更新 Access Token，攻击者拿到旧的 Refresh Token 可以无限刷新。</p>
     */
    public LoginResponse refresh(RefreshRequest request) {
        String refreshToken = request.getRefreshToken();

        // 1. 反向查找：token → userId
        Object userIdObj = redisTemplate.opsForValue().get(RT_LOOKUP_PREFIX + refreshToken);
        if (userIdObj == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        Long userId = Long.valueOf(userIdObj.toString());

        // 2. 正向校验：userId → token，确认匹配（防止 lookup key 存在但实际 token 已变更）
        Object storedToken = redisTemplate.opsForValue().get(RT_PREFIX + userId);
        if (storedToken == null || !refreshToken.equals(storedToken.toString())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // 3. 查用户
        SysUser user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != 1) {
            removeRefreshToken(userId);
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }

        // 4. 查角色
        List<String> roles = userMapper.selectRoleCodesByUserId(userId);

        // 5. 生成新 Token（刷新时双 Token 都更新，防止 Refresh Token 重放）
        String newAccessToken = jwtUtils.generateAccessToken(user.getId(), user.getUsername(), roles);
        String newRefreshToken = jwtUtils.generateRefreshToken();

        // 6. 先删旧的反向索引（旧 token 不再有效），再存新的
        redisTemplate.delete(RT_LOOKUP_PREFIX + refreshToken);
        saveRefreshToken(userId, newRefreshToken);

        log.info("Token 刷新成功: userId={}", userId);

        return new LoginResponse(newAccessToken, newRefreshToken, "Bearer", jwtUtils.getAccessTokenExpire());
    }

    /**
     * 退出登录 — 删除 Refresh Token，使刷新能力失效
     *
     * <p>注意：Access Token 在过期前仍然有效（JWT 无状态的代价）。<br>
     * 如果需要立即失效，需要引入 Token 黑名单（存 Redis）。<br>
     * 企业实践：Access Token 有效期设短（15 分钟），退出后最多 15 分钟自动失效。</p>
     *
     * @param userId 用户 ID
     */
    public void logout(Long userId) {
        removeRefreshToken(userId);
        log.info("用户退出登录: userId={}", userId);
    }

    /**
     * 存储 Refresh Token 到 Redis（双向索引 + TTL）
     *
     * @param userId       用户 ID
     * @param refreshToken 刷新令牌
     */
    private void saveRefreshToken(Long userId, String refreshToken) {
        long ttlSeconds = jwtUtils.getRefreshTokenExpire();
        redisTemplate.opsForValue().set(RT_PREFIX + userId, refreshToken, ttlSeconds, TimeUnit.SECONDS);
        redisTemplate.opsForValue().set(RT_LOOKUP_PREFIX + refreshToken, userId, ttlSeconds, TimeUnit.SECONDS);
    }

    /**
     * 从 Redis 中删除 Refresh Token（双向索引都删）
     *
     * @param userId 用户 ID
     */
    private void removeRefreshToken(Long userId) {
        // 先查旧 token 用于删反向索引
        Object oldToken = redisTemplate.opsForValue().get(RT_PREFIX + userId);
        if (oldToken != null) {
            redisTemplate.delete(RT_LOOKUP_PREFIX + oldToken);
        }
        redisTemplate.delete(RT_PREFIX + userId);
    }
}
