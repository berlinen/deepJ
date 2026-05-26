package com.deepjava.rbacsystem.service;

import com.deepjava.rbacsystem.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 用户权限缓存服务 — 缓存 userId → 权限编码集合，存入 Redis
 *
 * <h3>学习要点：Redis 用户权限缓存</h3>
 *
 * <p><b>1. 为什么缓存用户权限？</b><br>
 * 每个请求都需要查询"该用户有哪些权限"，如果每次都查 DB：<br>
 * - QPS 1000 时数据库每秒 1000 次多表 JOIN 查询（user→user_role→role→role_permission→permission）<br>
 * - 缓存后只有首次或刷新时查 DB，大幅降低数据库压力</p>
 *
 * <p><b>2. Redis Key 设计</b><br>
 * {@code rbac:user_perms:{userId}} → 该用户的权限编码集合<br>
 * 用冒号分隔命名空间（企业规范），如：<br>
 * - {@code rbac:user_perms:1} → 用户ID=1的权限集合<br>
 * - {@code rbac:user_perms:2} → 用户ID=2的权限集合</p>
 *
 * <p><b>3. 缓存清除时机</b><br>
 * - 用户角色变更 → 清除该用户缓存<br>
 * - 角色权限变更 → 清除所有相关用户缓存<br>
 * - 删除用户/角色 → 清除相关缓存<br>
 * - 用户注销/被禁用 → 主动清除（使 Token 失效）</p>
 *
 * <p><b>4. 面试追问：Redis SET vs String 存权限？</b><br>
 * - String（JSON）：{@code SET rbac:user_perms:1 "[\"user:list\",\"user:create\"]"} → 简单直接<br>
 * - Redis SET：{@code SADD rbac:user_perms:1 user:list user:create} → 支持 SISMEMBER 判断、SUNION 合并<br>
 * - 本项目用 String（JSON），因为权限集合小（<10个），整体读写比多次 SISMEMBER 快</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserPermissionService {

    private final UserMapper userMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    /** Redis Key 前缀：用户权限缓存 */
    private static final String USER_PERMS_PREFIX = "rbac:user_perms:";

    /** 缓存过期时间（分钟） */
    private static final long CACHE_TTL_MINUTES = 30;

    /**
     * 获取用户的权限编码集合（Redis 缓存优先，miss 后查 DB）
     *
     * <p>流程：<br>
     * 1. 查 Redis → 命中则返回<br>
     * 2. Miss → 多表 JOIN 查询 DB → 写入 Redis（带 TTL）→ 返回<br>
     * 面试追问：缓存穿透？→ 查不存在的 userId 每次都打 DB<br>
     * 解决方案：缓存空集合（TTL 缩短为 5 分钟）或布隆过滤器</p>
     *
     * @param userId 用户 ID
     * @return 权限编码集合
     */
    @SuppressWarnings("unchecked")
    public Set<String> getUserPermissionCodes(Long userId) {
        String cacheKey = USER_PERMS_PREFIX + userId;

        // 1. 查 Redis 缓存
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof Set) {
            return (Set<String>) cached;
        }

        // 2. 缓存 miss，从 DB 加载
        Set<String> permCodes = loadPermissionsFromDb(userId);

        // 3. 写入 Redis（带 TTL）
        // 即使是空集合也缓存（防缓存穿透），但 TTL 缩短
        long ttl = permCodes.isEmpty() ? 5 : CACHE_TTL_MINUTES;
        redisTemplate.opsForValue().set(cacheKey, permCodes, ttl, TimeUnit.MINUTES);

        log.debug("用户 {} 权限缓存已写入 Redis，权限数={}, TTL={}min", userId, permCodes.size(), ttl);
        return permCodes;
    }

    /**
     * 从数据库加载用户权限（多表 JOIN：user → user_role → role → role_permission → permission）
     *
     * @param userId 用户 ID
     * @return 权限编码集合
     */
    private Set<String> loadPermissionsFromDb(Long userId) {
        List<String> permCodes = userMapper.selectPermCodesByUserId(userId);
        log.debug("从 DB 加载用户权限: userId={}, perms={}", userId, permCodes);
        return permCodes != null ? new java.util.HashSet<>(permCodes) : Collections.emptySet();
    }

    /**
     * 清除用户权限缓存（用户角色变更时调用）
     *
     * <p>缓存清除策略：<br>
     * - userId != null：只清除该用户的缓存（精确清除）<br>
     * - userId == null：清除所有用户缓存（角色权限变更时，影响所有用户）</p>
     *
     * @param userId 用户 ID，null 表示清除所有用户缓存
     */
    public void clearUserPermCache(Long userId) {
        if (userId != null) {
            redisTemplate.delete(USER_PERMS_PREFIX + userId);
            log.debug("已清除用户 {} 的权限缓存", userId);
        } else {
            // 清除所有用户权限缓存（角色权限变更时）
            // 使用 keys 模式匹配（生产环境建议用 SCAN 替代 KEYS）
            var keys = redisTemplate.keys(USER_PERMS_PREFIX + "*");
            if (!keys.isEmpty()) {
                redisTemplate.delete(keys);
                log.debug("已清除 {} 个用户的权限缓存", keys.size());
            }
        }
    }

    /**
     * 清除所有用户权限缓存（角色权限变更时调用）
     */
    public void clearAllUserPermCache() {
        clearUserPermCache(null);
    }
}
