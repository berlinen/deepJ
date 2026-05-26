package com.deepjava.rbacsystem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.deepjava.rbacsystem.entity.SysPermission;
import com.deepjava.rbacsystem.mapper.PermissionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 权限缓存服务 — 从数据库加载 URL→权限编码映射，缓存到内存
 *
 * <h3>学习要点</h3>
 * <p><b>1. 为什么要缓存权限数据？</b><br>
 * 动态鉴权时，每个请求都需要查询"该 URL 需要哪些权限"。<br>
 * 如果每次都查 DB，高并发下数据库压力巨大。缓存后只有首次或刷新时查 DB。<br>
 * 生产环境用 Redis（支持分布式共享 + TTL 自动过期），开发阶段用 ConcurrentHashMap。</p>
 *
 * <p><b>2. URL→权限映射的数据结构</b><br>
 * Key = "HTTP方法:URL路径"，如 "GET:/api/v1/users"<br>
 * Value = 该 URL 需要的权限编码列表，如 ["user:list"]<br>
 * 为什么是 List 不是单个 String？→ 一个 URL 可能被多个权限覆盖（如管理员和普通用户都可访问）</p>
 *
 * <p><b>3. 权限热更新</b><br>
 * 修改数据库中的权限配置后，调用 {@link #refreshCache()} 即可刷新缓存，无需重启服务。<br>
 * 企业实践：管理后台修改权限后，发送 MQ 消息或调用 REST API 触发缓存刷新。<br>
 * 面试追问：为什么不用 @RefreshScope？→ @RefreshScope 重建整个 Bean，
 * 影响范围大且需要外部配置变更才能触发；手动缓存刷新更精细可控。</p>
 *
 * <p><b>4. ConcurrentHashMap 的局限性</b><br>
 * - 只适合单节点开发环境<br>
 * - 不支持 TTL（需手动过期）<br>
 * - 不支持分布式共享（多节点部署时各节点缓存不一致）<br>
 * 生产环境必须用 Redis：{@code redisTemplate.opsForValue().set(key, map, 30, TimeUnit.MINUTES)}</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionCacheService {

    private final PermissionMapper permissionMapper;

    /**
     * 内存缓存 — 开发环境替代 Redis
     * <p>Key = "METHOD:URL"（如 "GET:/api/v1/users"），Value = 权限编码列表</p>
     */
    private volatile Map<String, List<String>> urlPermMapCache = new ConcurrentHashMap<>();

    /** 缓存是否已初始化（懒加载：首次访问时从 DB 加载） */
    private volatile boolean initialized = false;

    /**
     * 获取 URL→权限映射（懒加载 + 缓存）
     *
     * <p>首次调用时从数据库加载，后续直接返回缓存。<br>
     * 生产环境替换为 Redis：先查 Redis，miss 后查 DB 并写回 Redis。</p>
     *
     * @return 不可变的 URL→权限映射
     */
    public Map<String, List<String>> getUrlPermissionMap() {
        if (!initialized) {
            synchronized (this) {
                if (!initialized) {
                    refreshCache();
                }
            }
        }
        return Collections.unmodifiableMap(urlPermMapCache);
    }

    /**
     * 刷新缓存 — 从数据库重新加载权限数据
     *
     * <p>触发时机：<br>
     * 1. 应用启动后首次访问（懒加载）<br>
     * 2. 管理后台修改权限后主动调用<br>
     * 3. 定时任务周期性刷新（如每 30 分钟）</p>
     *
     * <p>双重检查锁（Double-Checked Locking）保证线程安全：<br>
     * - 外层 if 避免每次都加锁（性能优化）<br>
     * - synchronized 块保证只有一个线程执行初始化<br>
     * - volatile 保证 initialized 变量对所有线程可见</p>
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

        // 原子替换缓存引用（避免并发读写冲突）
        this.urlPermMapCache = newMap;
        this.initialized = true;

        log.info("权限缓存已刷新，共 {} 条 URL 映射", newMap.size());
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
