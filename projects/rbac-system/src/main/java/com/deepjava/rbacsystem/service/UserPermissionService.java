package com.deepjava.rbacsystem.service;

import com.deepjava.rbacsystem.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户权限查询服务 — 查询用户拥有的权限编码集合
 *
 * <h3>学习要点</h3>
 * <p><b>1. 为什么需要单独的 Service？</b><br>
 * 动态鉴权时 DynamicAuthorizationManager 需要查询"当前用户有哪些权限"。<br>
 * 直接注入 UserMapper 也可以，但 Service 层可以加缓存，减少 DB 查询。<br>
 * 分层原则：Mapper 只做数据访问，Service 做业务逻辑 + 缓存。</p>
 *
 * <p><b>2. 权限缓存策略</b><br>
 * - 用户权限变更频率低（通常只在管理员修改角色/权限时才变）<br>
 * - 查询频率高（每个需要鉴权的请求都要查）<br>
 * - 因此缓存收益大，用 userId→permCodes 的内存 Map 缓存<br>
 * - 生产环境用 Redis：{@code SET user_perms:{userId} "user:list,user:create" EX 1800}</p>
 *
 * <p><b>3. 缓存一致性</b><br>
 * 当管理员修改用户角色/权限后，需要调用 {@link #clearUserPermCache(Long)} 清除该用户的缓存。<br>
 * 面试追问：缓存和数据库不一致怎么办？→ 修改 DB 后主动清缓存（Cache Aside Pattern），
 * 不要依赖 TTL 被动过期，否则有窗口期。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserPermissionService {

    private final UserMapper userMapper;

    /**
     * 用户权限缓存 — 开发环境替代 Redis
     * <p>Key = userId，Value = 该用户拥有的权限编码集合</p>
     */
    private final ConcurrentHashMap<Long, Set<String>> userPermCache = new ConcurrentHashMap<>();

    /**
     * 查询用户拥有的权限编码集合（带缓存）
     *
     * <p>缓存命中直接返回，miss 后查 DB 并写入缓存。<br>
     * 返回 Set 而不是 List，因为鉴权时需要用 contains() 做 O(1) 判断。</p>
     *
     * @param userId 用户 ID
     * @return 权限编码集合（如 {"user:list", "user:create", "role:manage"}）
     */
    public Set<String> getUserPermCodes(Long userId) {
        return userPermCache.computeIfAbsent(userId, this::loadUserPermCodesFromDb);
    }

    /**
     * 清除指定用户的权限缓存
     *
     * <p>在以下场景调用：<br>
     * 1. 管理员修改用户角色分配<br>
     * 2. 管理员修改角色关联的权限<br>
     * 3. 用户退出登录（下次登录重新加载）</p>
     *
     * @param userId 用户 ID，null 时清除所有用户缓存
     */
    public void clearUserPermCache(Long userId) {
        if (userId == null) {
            userPermCache.clear();
            log.info("已清除所有用户权限缓存");
        } else {
            userPermCache.remove(userId);
            log.info("已清除用户权限缓存: userId={}", userId);
        }
    }

    /**
     * 从数据库加载用户权限编码
     *
     * <p>关联路径：sys_user → sys_user_role → sys_role_permission → sys_permission<br>
     * 对应 UserMapper.selectPermCodesByUserId() 的 @Select 多表联查。</p>
     *
     * @param userId 用户 ID
     * @return 权限编码集合
     */
    private Set<String> loadUserPermCodesFromDb(Long userId) {
        List<String> permCodes = userMapper.selectPermCodesByUserId(userId);
        log.debug("从 DB 加载用户权限: userId={}, perms={}", userId, permCodes);
        return permCodes != null ? new HashSet<>(permCodes) : Collections.emptySet();
    }
}
