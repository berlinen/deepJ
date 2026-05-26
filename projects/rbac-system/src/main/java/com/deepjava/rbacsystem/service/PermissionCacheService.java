package com.deepjava.rbacsystem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.deepjava.rbacsystem.entity.SysPermission;
import com.deepjava.rbacsystem.mapper.PermissionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 权限缓存服务 — 从数据库加载 URL→权限编码映射，缓存到 Redis
 *
 * <h3>学习要点：Redis 缓存实战</h3>
 *
 * <p><b>1. 缓存策略：Cache Aside Pattern</b><br>
 * - 读：先查 Redis → miss 后查 DB → 写入 Redis<br>
 * - 写：先更新 DB → 再删除 Redis 缓存<br>
 * 这是最简单也最常用的缓存策略，适合大多数场景。</p>
 *
 * <p><b>2. Redis Key 设计</b><br>
 * {@code rbac:perm:url_map} → 整个 URL→权限映射 Map（JSON 格式）<br>
 * 为什么不用 Hash 结构？→ 权限数据量小（5-20 条），整体读写更简单高效。<br>
 * Hash 适合大对象的部分字段更新场景（如用户信息）。</p>
 *
 * <p><b>3. TTL（过期时间）设计</b><br>
 * - 设置 30 分钟 TTL，防止缓存长期不刷新<br>
 * - 权限变更时主动调用 refreshCache() 刷新<br>
 * - TTL + 主动刷新 = 双保险<br>
 * 面试追问：缓存穿透/击穿/雪崩？→ 见学习笔记</p>
 *
 * <p><b>4. 面试追问：Redis 缓存和 ConcurrentHashMap 的区别？</b><br>
 * - ConcurrentHashMap：单 JVM 内存，不支持分布式共享，不支持 TTL，重启丢失<br>
 * - Redis：独立进程，支持分布式共享、TTL 自动过期、持久化（RDB/AOF）<br>
 * - 生产环境必须用 Redis（多节点部署时各节点缓存一致）</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionCacheService {

    private final PermissionMapper permissionMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    /** Redis Key：URL→权限映射缓存 */
    private static final String PERM_CACHE_KEY = "rbac:perm:url_map";

    /** 缓存过期时间（分钟） */
    private static final long CACHE_TTL_MINUTES = 30;

    /**
     * 获取 URL→权限映射（Redis 缓存优先，miss 后查 DB）
     *
     * <p>Cache Aside 读流程：<br>
     * 1. 查 Redis → 命中则直接返回<br>
     * 2. Redis miss → 查 DB → 写入 Redis（带 TTL）→ 返回</p>
     *
     * @return 不可变的 URL→权限映射
     */
    @SuppressWarnings("unchecked")
    public Map<String, List<String>> getUrlPermissionMap() {
        // 1. 先查 Redis 缓存
        Object cached = redisTemplate.opsForValue().get(PERM_CACHE_KEY);
        if (cached instanceof Map) {
            return Collections.unmodifiableMap((Map<String, List<String>>) cached);
        }

        // 2. 缓存 miss，从 DB 加载并写入 Redis
        return refreshCache();
    }

    /**
     * 刷新缓存 — 从数据库重新加载权限数据到 Redis
     *
     * <p>触发时机：<br>
     * 1. 首次访问（缓存 miss）<br>
     * 2. 管理后台修改权限后主动调用<br>
     * 3. 定时任务周期性刷新</p>
     *
     * <p>写入 Redis 时设置 TTL，防止缓存长期不刷新导致数据陈旧。<br>
     * 企业实践：管理后台修改权限后，发送 MQ 消息通知所有节点刷新缓存。</p>
     *
     * @return 刷新后的 URL→权限映射
     */
    public Map<String, List<String>> refreshCache() {
        // 查询所有有 URL 映射且未删除的权限
        List<SysPermission> perms = permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>()
                        .isNotNull(SysPermission::getResourceUrl)
                        .ne(SysPermission::getResourceUrl, "")
                        .eq(SysPermission::getIsDeleted, 0)
        );

        // 构建 URL→权限编码映射：按 "METHOD:URL" 分组
        Map<String, List<String>> newMap = perms.stream()
                .collect(Collectors.groupingBy(
                        p -> buildKey(p.getMethod(), p.getResourceUrl()),
                        Collectors.mapping(SysPermission::getPermCode, Collectors.toList())
                ));

        // 写入 Redis（带 TTL）
        redisTemplate.opsForValue().set(PERM_CACHE_KEY, newMap, CACHE_TTL_MINUTES, TimeUnit.MINUTES);

        log.info("权限缓存已刷新到 Redis，共 {} 条 URL 映射，TTL={}min", newMap.size(), CACHE_TTL_MINUTES);
        return newMap;
    }

    /**
     * 查询指定 URL+方法需要的权限编码列表
     *
     * @param method HTTP 方法（GET/POST/PUT/DELETE）
     * @param url    请求 URL
     * @return 权限编码列表，URL 不在权限表中返回空列表（表示公开接口）
     */
    public List<String> getRequiredPermissions(String method, String url) {
        String key = buildKey(method, url);
        return getUrlPermissionMap().getOrDefault(key, Collections.emptyList());
    }

    /**
     * 构建缓存 Key — "HTTP方法:URL路径"
     *
     * <p>为什么用 METHOD:URL 而不是只用 URL？<br>
     * 同一个 URL 不同方法可能需要不同权限：<br>
     * - GET /api/v1/users → 需要 user:list 权限<br>
     * - POST /api/v1/users → 需要 user:create 权限</p>
     *
     * @param method HTTP 方法，可能为 null（menu 类权限没有 method）
     * @param url    请求 URL
     * @return 缓存 Key
     */
    private String buildKey(String method, String url) {
        return (method != null ? method.toUpperCase() : "ALL") + ":" + url;
    }
}
