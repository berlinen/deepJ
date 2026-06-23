# RBAC 项目一页纸总览（面试速查）

> 按请求链路从上到下，每层：核心类 → 面试必答题 → 设计亮点。

---

## 请求全链路

```
HTTP 请求
  │
  ▼
┌─ SecurityFilterChain (SecurityConfig.java) ──────────────────┐
│  csrf().disable() → session(STATELESS) → permitAll(/auth/**) │
│  → anyRequest.access(DynamicAuthorizationManager)             │
│  → addFilterBefore(jwtFilter, UsernamePasswordFilter)         │
│  → EntryPoint(401) + DeniedHandler(403)                       │
└───────────────────────────────────────────────────────────────┘
  │
  ▼
┌─ JwtAuthenticationFilter (OncePerRequestFilter) ─────────────┐
│  1. resolveToken(): 提取 Bearer Token                         │
│  2. validateToken(): 校验签名 + 过期时间                        │
│  3. parseToken(): 提取 userId/username/authorities            │
│  4. 构建 Authentication → setSecurityContext()                │
└───────────────────────────────────────────────────────────────┘
  │
  ▼
┌─ DynamicAuthorizationManager ────────────────────────────────┐
│  1. 提取 METHOD:URL → buildKey("GET:/api/v1/users")          │
│  2. 查 PermissionCacheService → 获取所需权限                    │
│  3. 支持通配符 "*/**" 匹配                                     │
│  4. 从 SecurityContext 取用户权限 → 比对交集                    │
└───────────────────────────────────────────────────────────────┘
  │
  ▼
┌─ Controller (UserController / RoleController) ───────────────┐
│  @PreAuthorize → RESTful API → Result<T> 统一响应              │
│  @OperationLog("用户管理","列表查询") → AOP 审计                │
└───────────────────────────────────────────────────────────────┘
  │
  ▼
┌─ Service (UserService / RoleService) ────────────────────────┐
│  @Transactional → DTO→Entity 转换 → BCrypt 加密               │
│  分页(LambdaQueryWrapper) + 条件查询                           │
└───────────────────────────────────────────────────────────────┘
  │
  ▼
┌─ Mapper (UserMapper / RoleMapper) ───────────────────────────┐
│  BaseMapper 零 SQL CRUD                                       │
│  @Select 自定义多表 JOIN (3表查角色, 4表查权限)                  │
└───────────────────────────────────────────────────────────────┘
  │
  ▼
┌─ 基础设施层 ─────────────────────────────────────────────────┐
│  MP 分页/乐观锁插件 | 审计自动填充 | Redis 序列化               │
│  全局异常处理器 | BaseEntity 公共字段 | 枚举规范化               │
└───────────────────────────────────────────────────────────────┘
```

---

## 6 层速查表

| 层 | 核心类 | 面试必答题 | 设计亮点 |
|----|--------|-----------|---------|
| **实体** | BaseEntity, SysUser | 为什么抽 BaseEntity？逻辑删为什么用 `int`？ | 审计 4 字段自动填充，`@Version` 乐观锁 |
| **基础设施** | GlobalExceptionHandler, Result, ErrorCodeEnum | @RestControllerAdvice 和 @ControllerAdvice 区别？ | 错误码分段设计（1000-2999） |
| **Mapper** | MybatisPlusConfig, UserMapper | 分页插件原理？`#{}` vs `${}`？ | 插件链（分页+乐观锁），H2 测试隔离 |
| **安全** | SecurityConfig, JwtUtils, JwtFilter, DynamicAuthManager | Security Filter 链顺序？JWT 过期怎么办？ | 双 Token 架构，动态 RBAC 权限 |
| **业务** | UserService, RoleController, OperationLogAspect | @Transactional 失效场景？DTO 分层原因？ | 三级缓存刷新，AOP 审计日志 |
| **测试** | UserServiceTest, UserControllerTest | Mockito vs MockMvc？测安全怎么先登录？ | 三维测试（认证/授权/业务），热更新验证 |

---

## JWT 双 Token 架构

| | Access Token | Refresh Token |
|---|---|---|
| 格式 | JWT (header.payload.signature) | UUID |
| 有效期 | 15 min | 7 天 |
| 存储 | 客户端内存/Cookie | Redis（双向索引） |
| 验证 | 纯本地（签名校验） | 查 Redis |
| 场景 | 每次 API 请求 | Token 过期时刷新 |

**刷新流程**：POST /auth/refresh → 校验 RefreshToken → 比对 Redis 一致性 → 生成新 Access → 续期 7 天

---

## 缓存策略

| 缓存 | Key | Value | TTL | 刷新时机 |
|------|-----|-------|-----|---------|
| 权限定义 | `rbac:perm:url_map` | `Map<String, Set<String>>` | 30min | 角色权限变更 |
| 用户权限 | `rbac:perm:user:{userId}` | `Set<String>` | 30min | 角色变更/用户删除 |
| Refresh Token 正向 | `auth:refresh:user:{userId}` | token 值 | 7d | 登录/登出 |
| Refresh Token 反向 | `auth:refresh:token:{token}` | userId | 7d | 登录/登出 |

**反穿透**：空权限集合也缓存，TTL = 5 分钟

---

## 核心面试题清单（按频率排序）

1. JWT 过期后怎么办？为什么要双 Token？
2. Spring Security Filter 链是怎么工作的？
3. 动态 RBAC 权限是怎么实现的？和 `@PreAuthorize("hasRole")` 有什么区别？
4. `@Transactional` 失效的 3 种场景？
5. 为什么需要 DTO 分层？Entity 为什么不直接返回？
6. 分页插件的原理？为什么 `PaginationInnerInterceptor` 要放第一个？
7. AOP 是怎么实现的？`@Around` 和 `@Before` 区别？
8. 缓存一致性怎么保证？Cache Aside 是什么？
9. Redis 为什么用双向索引？
10. Mockito 和 MockMvc 分别在什么层用？测安全怎么先登录？

---

## 项目技术栈

| 组件 | 版本/选择 | 理由 |
|------|----------|------|
| Java | 21 LTS | 最新 LTS，虚拟线程、record |
| Spring Boot | 3.x | Security 6 API |
| Spring Security | 6.x | Filter Chain Bean 配置 |
| MyBatis-Plus | 3.5.x | 零 SQL CRUD |
| Redis | Lettuce 客户端 | 非阻塞、连接池 |
| H2 | 内存数据库 | 测试隔离 |
| JUnit 5 + Mockito | 测试 | 标准组合 |
