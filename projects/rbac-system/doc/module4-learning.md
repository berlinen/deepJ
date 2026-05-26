# RBAC 项目模块四 — 动态 RBAC 权限控制学习笔记

> 对应 TARGET.md 的"模块四：动态 RBAC 权限控制（第 11-14 天）"。

---

## 需求背景

模块三实现了 JWT 认证（知道"你是谁"），模块四要解决授权问题（知道"你能做什么"）。

静态鉴权在 SecurityConfig 中硬编码 `.requestMatchers("/api/v1/users").hasAuthority("user:list")`，每次新增接口都要改代码 + 重启服务。动态鉴权从数据库读取 URL→权限映射，运行时判断，修改数据库即可生效。

---

## 架构思路

```
动态鉴权流程：

请求到达 SecurityFilterChain
  ├── /h2-console/**        → permitAll（SecurityConfig 直接放行）
  ├── /api/v1/auth/**       → permitAll（SecurityConfig 直接放行）
  └── 其他请求              → DynamicAuthorizationManager.check()
        ├── 1. 查 URL→权限映射（PermissionCacheService，带缓存）
        ├── 2. URL 不在权限表中 → 需要认证但无需特定权限
        ├── 3. URL 在权限表中 → 查用户权限（UserPermissionService，带缓存）
        └── 4. 用户权限 ∩ 所需权限 ≠ 空 → 放行；否则 → 403
```

各组件职责：

| 组件 | 职责 |
|------|------|
| PermissionCacheService | 从 DB 加载 URL→权限映射，缓存到内存/Redis |
| UserPermissionService | 查询用户拥有的权限编码集合，缓存到内存/Redis |
| DynamicAuthorizationManager | 实现 AuthorizationManager，动态鉴权入口 |
| SecurityConfig | 注册 DynamicAuthorizationManager 到 anyRequest() |
| UserController | 演示动态鉴权效果的 REST API |

---

## 代码路径

| 文件 | 说明 |
|------|------|
| `src/main/java/.../service/PermissionCacheService.java` | URL→权限映射缓存服务 |
| `src/main/java/.../service/UserPermissionService.java` | 用户权限查询 + 缓存服务 |
| `src/main/java/.../security/DynamicAuthorizationManager.java` | 动态权限校验管理器 |
| `src/main/java/.../controller/UserController.java` | 用户管理 Controller（演示动态鉴权） |
| `src/main/java/.../config/SecurityConfig.java` | 安全配置（模块四更新：动态鉴权） |
| `src/main/java/.../common/ErrorCode.java` | 新增 PERMISSION_DENIED(1006) |
| `src/test/java/.../security/DynamicAuthorizationTest.java` | 动态鉴权集成测试（16 项） |

---

## 核心原理

### 1. 动态鉴权 vs 静态鉴权

| | 静态鉴权 | 动态鉴权 |
|---|---|---|
| **配置方式** | SecurityConfig 硬编码 | 数据库配置 |
| **修改权限** | 改代码 + 重启 | 改数据库 + 刷新缓存 |
| **适用场景** | 接口少且固定 | 接口多且变化频繁 |
| **维护成本** | 高（每次加接口要改配置） | 低（管理员后台配置） |
| **Spring Security 6 实现** | `requestMatchers().hasAuthority()` | `anyRequest().access(authManager)` |

**面试追问**：为什么不全部用动态鉴权？→ 简单固定的接口（如 `/auth/**`）用静态更清晰，动态鉴权有缓存延迟。

### 2. AuthorizationManager 接口

Spring Security 6 用 `AuthorizationManager<RequestAuthorizationContext>` 替代了旧版的 `FilterSecurityInterceptor + AccessDecisionManager + AccessDecisionVoter` 三件套。

```java
public interface AuthorizationManager<T> {
    AuthorizationDecision check(Supplier<Authentication> authentication, T context);
}
```

- 返回 `new AuthorizationDecision(true)` → 放行
- 返回 `new AuthorizationDecision(false)` → 拒绝（触发 403）

**面试追问**：FilterSecurityInterceptor 还能用吗？→ 可以，但已标记为 deprecated，新项目用 AuthorizationManager。

### 3. URL→权限映射的缓存设计

```
数据库 sys_permission 表：
  perm_code="user:list",  resource_url="/api/v1/users",  method="GET"
  perm_code="user:create", resource_url="/api/v1/users",  method="POST"
  perm_code="user:update", resource_url="/api/v1/users/*", method="PUT"
  perm_code="user:delete", resource_url="/api/v1/users/*", method="DELETE"

内存缓存 urlPermMapCache：
  "GET:/api/v1/users"     → ["user:list"]
  "POST:/api/v1/users"    → ["user:create"]
  "PUT:/api/v1/users/*"   → ["user:update"]
  "DELETE:/api/v1/users/*" → ["user:delete"]
```

**为什么用 "METHOD:URL" 作为 Key？** → 同一个 URL 不同方法可能需要不同权限：GET /users 需要 user:list，POST /users 需要 user:create。

**懒加载 + 双重检查锁**：
1. 首次访问时从 DB 加载（避免启动时加载浪费）
2. 双重检查锁（Double-Checked Locking）保证线程安全
3. volatile 保证 initialized 变量对所有线程可见

### 4. 通配符匹配

权限表中 `resource_url` 支持通配符：
- `*` 匹配一层路径：`/api/v1/users/*` 匹配 `/api/v1/users/1` 但不匹配 `/api/v1/users/1/roles`
- `**` 匹配多层路径：`/api/v1/roles/**` 匹配 `/api/v1/roles/1`、`/api/v1/roles/1/permissions`

匹配优先级：精确匹配 > 通配符匹配。

**面试追问**：为什么不用 Spring 的 AntPathMatcher？→ AntPathMatcher 功能更强但性能较差，简单的 * 和 ** 通配符手写更高效。生产环境如果路由规则复杂可以用 AntPathMatcher。

### 5. 权限热更新

```
管理员修改权限 → 调用 PermissionCacheService.refreshCache() → 清除 URL→权限映射缓存
              → 调用 UserPermissionService.clearUserPermCache(userId) → 清除用户权限缓存
              → 下次请求时缓存 miss → 从 DB 重新加载 → 权限立即生效
```

**为什么不用 @RefreshScope？** → @RefreshScope 重建整个 Bean，影响范围大且需要外部配置变更触发；手动缓存刷新更精细可控。

**企业实践**：管理后台修改权限后，发送 MQ 消息，所有节点消费消息后刷新缓存。

### 6. Cache Aside Pattern 缓存一致性

```
读：先查缓存 → miss 查 DB → 写回缓存
写：先改 DB → 再清缓存
```

关键原则：修改 DB 后主动清缓存，不要依赖 TTL 被动过期，否则有窗口期（缓存中是旧数据）。

---

## 数据流详解

### 动态鉴权流程

```
1. 请求到达 DynamicAuthorizationManager.check()
   ├── extractMethod + URI → "DELETE" + "/api/v1/users/1"
   │
   ├── findRequiredPermissions()
   │   ├── 精确匹配 "DELETE:/api/v1/users/1" → miss
   │   └── 通配符匹配 "DELETE:/api/v1/users/*" → hit → ["user:delete"]
   │
   ├── URL 在权限表中 → 必须认证
   │   ├── authentication.get() → 获取认证对象
   │   ├── auth.getPrincipal() → userId (Long)
   │   └── userPermissionService.getUserPermCodes(userId) → 用户权限集合
   │
   └── 判断：user:delete ∈ 用户权限集合？
       ├── 是 → AuthorizationDecision(true) → 放行
       └── 否 → AuthorizationDecision(false) → 403
```

---

## 测试要点

### DynamicAuthorizationTest — 集成测试（16 项）

| 测试组 | 验证什么 | 数量 |
|--------|----------|------|
| PermissionCacheTests | 缓存加载、URL 映射、刷新缓存、不存在 URL | 5 |
| UserPermissionTests | admin 全权限、zhangsan 只有 user:list、缓存清除重载 | 3 |
| AdminAuthTests | admin 访问 GET/POST/PUT/DELETE 全部 200 | 4 |
| ZhangsanAuthTests | zhangsan GET 200、POST/PUT/DELETE 全部 403 | 4 |

---

## 面试题延伸

1. **动态鉴权 vs 静态鉴权** → 动态从 DB 读映射可热更新，静态硬编码需重启；简单接口用静态更清晰
2. **AuthorizationManager vs FilterSecurityInterceptor** → 前者 Spring Security 6 新接口，后者 deprecated
3. **权限热更新方案** → 修改 DB + 刷新缓存（手动/MQ），不依赖 @RefreshScope
4. **Cache Aside Pattern** → 先改 DB 再清缓存，避免 TTL 窗口期
5. **URL 通配符匹配** → `*` 单层、`**` 多层，优先精确匹配
6. **ConcurrentHashMap 缓存的局限** → 无 TTL、无分布式共享，生产用 Redis
7. **为什么用 "METHOD:URL" 做 Key** → 同 URL 不同方法可能需要不同权限
8. **@PreAuthorize 和 DynamicAuthorizationManager 同时用** → 独立生效，Filter 层先判断，Controller 层后判断；推荐只用一种

---

## 练习

1. 在 data.sql 中新增一个权限 `user:export → GET:/api/v1/users/export`，测试 admin 能访问而 zhangsan 不能
2. 实现 `PermissionCacheService.refreshCache()` 的 REST API 端点，供管理后台调用（需要 ROLE_ADMIN 权限）
3. 用 Redis 替换 ConcurrentHashMap 缓存（引入 spring-boot-starter-data-redis）
4. 用 Spring 的 AntPathMatcher 替换手写的通配符匹配
5. 写一个测试验证"权限热更新"：修改数据库权限 → 刷新缓存 → 验证权限立即变更

---

## 进度记录

- 2026-05-26：完成模块四（动态 RBAC 权限控制）
  - 缓存服务：PermissionCacheService（URL→权限映射）、UserPermissionService（用户权限查询 + 缓存）
  - 动态鉴权：DynamicAuthorizationManager（AuthorizationManager 实现 + 通配符匹配）
  - Controller：UserController（演示动态鉴权效果）
  - 配置：SecurityConfig 更新（anyRequest().access(dynamicAuthManager)）
  - ErrorCode：新增 PERMISSION_DENIED(1006)
  - 测试：16 项动态鉴权集成测试，全部通过
