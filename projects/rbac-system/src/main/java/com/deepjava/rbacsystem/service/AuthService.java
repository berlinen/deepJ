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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 认证服务 — 登录、刷新 Token、退出的业务逻辑
 *
 * <h3>学习要点</h3>
 * <p><b>1. 登录流程（5 步）</b><br>
 * 1) 查用户 → 2) 验密码 → 3) 检查状态 → 4) 查权限 → 5) 生成双 Token<br>
 * 面试追问：为什么不在 Token 里放密码？→ JWT Payload 是 Base64 编码（非加密），
 * 任何人都能解码看到内容，所以只能放 userId/username 等非敏感信息。</p>
 *
 * <p><b>2. Refresh Token 存储</b><br>
 * 生产环境用 Redis：{@code SET refresh_token:{userId} {token} EX 604800}<br>
 * 当前开发阶段用内存 Map（ConcurrentHashMap），H2 环境下无需 Redis 依赖。<br>
 * 面试追问：Redis 和内存 Map 的区别？→ Redis 支持持久化、过期、分布式共享，
 * 内存 Map 只适合单节点开发环境。</p>
 *
 * <p><b>3. 密码验证逻辑</b><br>
 * {@code passwordEncoder.matches(明文, 哈希)} → boolean<br>
 * 永远不要把明文密码和哈希搞反！matches 第一个参数是明文，第二个是数据库存的哈希。</p>
 *
 * <p><b>4. 为什么用户不存在和密码错误返回同一个错误码？</b><br>
 * 安全规范：不能让攻击者通过错误信息判断用户名是否存在（用户名枚举攻击）。
 * 统一返回"用户名或密码错误"，不暴露具体原因。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    /**
     * 内存版 Refresh Token 存储（开发环境替代 Redis）
     * <p>key=userId, value=refreshToken。生产环境替换为 RedisTemplate。</p>
     */
    private final Map<Long, String> refreshTokenStore = new ConcurrentHashMap<>();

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

        // 6. 存储 Refresh Token（生产环境存 Redis）
        refreshTokenStore.put(user.getId(), refreshToken);

        log.info("用户登录成功: userId={}, username={}", user.getId(), user.getUsername());

        return new LoginResponse(accessToken, refreshToken, "Bearer", jwtUtils.getAccessTokenExpire());
    }

    /**
     * 刷新 Token — 用 Refresh Token 换新的 Access Token
     *
     * <p>流程：<br>
     * 1. 遍历 refreshTokenStore 找到对应的 userId<br>
     * 2. 验证 refreshToken 是否匹配<br>
     * 3. 查用户状态和权限<br>
     * 4. 生成新的 Access Token 和 Refresh Token（刷新时双 Token 都更新）</p>
     *
     * <p>生产环境优化：用 Redis Hash 双向索引<br>
     * - refresh_token:{userId} → refreshToken（正向查找）<br>
     * - refresh_token_lookup:{refreshToken} → userId（反向查找）<br>
     * 避免遍历，O(1) 查找。</p>
     */
    public LoginResponse refresh(RefreshRequest request) {
        // 查找 refreshToken 对应的 userId
        Long userId = null;
        String storedToken = null;
        for (Map.Entry<Long, String> entry : refreshTokenStore.entrySet()) {
            if (request.getRefreshToken().equals(entry.getValue())) {
                userId = entry.getKey();
                storedToken = entry.getValue();
                break;
            }
        }

        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // 查用户
        SysUser user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != 1) {
            refreshTokenStore.remove(userId);
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }

        // 查权限
        List<String> roles = userMapper.selectRoleCodesByUserId(userId);

        // 生成新 Token（刷新时双 Token 都更新，防止 Refresh Token 重放）
        String newAccessToken = jwtUtils.generateAccessToken(user.getId(), user.getUsername(), roles);
        String newRefreshToken = jwtUtils.generateRefreshToken();
        refreshTokenStore.put(userId, newRefreshToken);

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
        refreshTokenStore.remove(userId);
        log.info("用户退出登录: userId={}", userId);
    }
}
