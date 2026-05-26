# RBAC 项目：JWT 认证 + 动态 RBAC + RESTful API + AOP 日志（模块三 ~ 模块五）

## 需求背景

模块一 & 二完成了项目骨架（5 张 RBAC 表 + 统一基础设施），本阶段实现完整认证授权链路：

- 用户登录后获得 Access Token（JWT，15 分钟）和 Refresh Token（UUID，7 天）
- 每个请求经过 JWT Filter 认证后，由 DynamicAuthorizationManager 从数据库动态判断权限
- RESTful API 提供用户/角色管理，AOP 切面自动记录操作日志

## 架构思路

```
请求链路：

HTTP Request
  → JwtAuthenticationFilter（解析 Bearer Token → 注入 SecurityContext）
  → DynamicAuthorizationManager（查 URL→权限映射 → 查用户权限 → 判断交集）
  → Controller（处理业务）
  → OperationLogAspect（@Around 记录操作日志）

认证链路：

POST /api/v1/auth/login
  → AuthService.login()
    → UserMapper.selectOne（查用户）
    → PasswordEncoder.matches（BCrypt 验证）
    → JwtUtils.generateAccessToken（签发 JWT）
    → JwtUtils.generateRefreshToken（生成 UUID）
    → refreshTokenStore.put（存内存/Redis）
  → 返回 { accessToken, refreshToken, tokenType, expiresIn }
```

## 代码路径

### 模块三：JWT 认证体系

| 文件 | 说明 |
|------|------|
| `security/JwtUtils.java` | JWT 生成、解析、验证。双 Token 机制核心 |
| `security/JwtAuthenticationFilter.java` | OncePerRequestFilter，从 Bearer Token 解析认证 |
| `security/JwtAuthenticationEntryPoint.java` | Filter 层 401 处理（未认证） |
| `security/JwtAccessDeniedHandler.java` | Filter 层 403 处理（无权限） |
| `service/AuthService.java` | 登录、刷新 Token、退出业务逻辑 |
| `controller/AuthController.java` | 认证 API：login / refresh / logout |
| `dto/LoginRequest.java` | 登录请求 DTO（username + password + @NotBlank） |
| `dto/LoginResponse.java` | 登录响应 DTO（accessToken + refreshToken + tokenType + expiresIn） |
| `dto/RefreshRequest.java` | 刷新请求 DTO（refreshToken + @NotBlank） |

### 模块四：动态 RBAC 权限控制

| 文件 | 说明 |
|------|------|
| `security/DynamicAuthorizationManager.java` | 实现 AuthorizationManager，动态鉴权核心 |
| `service/PermissionCacheService.java` | URL→权限映射缓存（懒加载 + 双重检查锁） |
| `service/UserPermissionService.java` | 用户权限集合缓存（ConcurrentHashMap.computeIfAbsent） |

### 模块五：RESTful API + AOP 日志

| 文件 | 说明 |
|------|------|
| `controller/UserController.java` | 用户 CRUD + 角色分配 |
| `controller/RoleController.java` | 角色 CRUD + 权限分配 |
| `service/UserService.java` | 用户业务逻辑（@Transactional 事务设计） |
| `service/RoleService.java` | 角色业务逻辑 + 缓存失效 |
| `aspect/OperationLog.java` | 自定义注解（module + action） |
| `aspect/OperationLogAspect.java` | @Around 切面，自动记录操作日志 |
| `entity/SysOperationLog.java` | 操作日志实体（不继承 BaseEntity，不可变审计） |
| `dto/UserVO.java` / `RoleVO.java` | 响应 VO（隔离 API 模型和数据库模型） |
| `dto/UserCreateRequest.java` / `UserUpdateRequest.java` | 请求 DTO + @Valid 校验 |
| `common/PageResult.java` | 通用分页包装器 |

---

## 核心原理

### 1. JWT 双 Token 机制

**为什么不用单 Token？**

单个 Access Token 过期后用户必须重新登录，体验差。双 Token 机制：
- Access Token（15 分钟）：每次请求携带，短期有效，减少被盗风险
- Refresh Token（7 天）：仅用于刷新 Access Token，存 Redis 可主动失效

**为什么 Refresh Token 不做成 JWT？**

JWT 一旦签发无法撤回（除非加黑名单）。Refresh Token 需要支持"踢人下线"——删除 Redis 中的记录即可失效。UUID 更适合这个场景。

**JWT 结构（Header.Payload.Signature）：**
```
Header:    {"alg":"HS256","typ":"JWT"}                     → Base64
Payload:   {"sub":"1","username":"admin","roles":["ROLE_ADMIN"],"type":"access","iat":...,"exp":...} → Base64
Signature: HMAC-SHA256(Base64(Header) + "." + Base64(Payload), secret) → Hex
```

面试追问：
- JWT 能防篡改但不能加密，不要在 Payload 放密码
- HS256 vs RS256？→ HS256 简单高效（单体），RS256 公钥验证私钥签发（微服务）
- 密钥长度 ≥ 256 bits（32 字节），HS256 强制要求

### 2. JwtAuthenticationFilter 认证流程

```
HTTP Request 到达
  → resolveToken(): 从 Authorization Header 提取 "Bearer xxx"
  → validateToken(): 验证签名 + 过期时间
  → parseToken(): 提取 Claims（userId, username, roles）
  → 构建 UsernamePasswordAuthenticationToken（principal=userId, authorities=roles）
  → SecurityContextHolder.getContext().setAuthentication(auth)
  → filterChain.doFilter(): 放行到下一层
```

**为什么不查数据库？** JWT 自包含用户信息，解析 Token 就知道"谁"和"有什么角色"，减少 DB 压力。代价是权限变更需要等 Token 过期。

**为什么继承 OncePerRequestFilter？** 保证每个请求只执行一次（forward/include 场景下 GenericFilterBean 可能多次执行）。

### 3. 动态 RBAC 鉴权（DynamicAuthorizationManager）

**静态鉴权 vs 动态鉴权：**
- 静态：`requestMatchers("/api/v1/users").hasAuthority("user:list")` → 改代码+重启
- 动态：从 `sys_permission` 表读 URL→权限映射 → 改数据库即生效

**鉴权 4 步流程：**
1. 提取 HTTP 方法 + URI → 构建 Key `"GET:/api/v1/users"`
2. 查 PermissionCacheService：该 URL 需要哪些权限？
3. URL 不在权限表 → 仅需认证（等价于 `.authenticated()`）
4. URL 在权限表 → 查 UserPermissionService 获取用户权限 → 判断交集

**通配符匹配：**
- 精确匹配：`"DELETE:/api/v1/users"` 直接命中
- 单层通配：`"DELETE:/api/v1/users/*"` 匹配 `/api/v1/users/1`
- 多层通配：`"ALL:/api/v1/roles/**"` 匹配所有子路径

### 4. 权限缓存设计

**PermissionCacheService（URL→权限映射）：**
- 数据结构：`Map<"GET:/api/v1/users", ["user:list"]>`
- 懒加载 + 双重检查锁（volatile + synchronized）
- 缓存刷新：`refreshCache()` 从 DB 重新加载
- 生产环境用 Redis：`SET sys:url_perm_map {json} EX 1800`

**UserPermissionService（用户→权限集合）：**
- 数据结构：`Map<userId, Set<"user:list", "user:create">>`
- `ConcurrentHashMap.computeIfAbsent`：缓存 miss 时自动加载
- 缓存清除：角色/权限变更后调用 `clearUserPermCache(userId)`

面试追问：缓存不一致怎么办？→ Cache Aside Pattern：修改 DB 后主动清缓存，不依赖 TTL 被动过期。

### 5. Spring Security 6 配置要点

```java
http
    .csrf(csrf -> csrf.disable())                    // JWT 不依赖 Cookie
    .sessionManagement(s -> s.sessionCreationPolicy(STATELESS))  // 无 Session
    .authorizeHttpRequests(auth -> auth
        .requestMatchers("/api/v1/auth/**").permitAll()
        .anyRequest().access(dynamicAuthorizationManager)  // 动态 RBAC
    )
    .exceptionHandling(ex -> ex
        .authenticationEntryPoint(entryPoint)        // Filter 层 401
        .accessDeniedHandler(deniedHandler)           // Filter 层 403
    )
    .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
```

**为什么 `exceptionHandling` 不用 `@RestControllerAdvice`？**
Filter 层在 Spring MVC 之前执行，`@ExceptionHandler` 管不到。必须用 `AuthenticationEntryPoint` / `AccessDeniedHandler` 处理 Filter 层的 401/403。

### 6. Service 层事务设计

**@Transactional 关键规则：**
- 默认只回滚 `RuntimeException`，受检异常不回滚 → 加 `rollbackFor = Exception.class`
- 只读事务：`@Transactional(readOnly = true)` 告知 DB 只做读操作
- 事务不生效的坑：同类内部方法调用不经过 AOP 代理

**角色分配事务：**
```
@Transactional
assignRoles(userId, roleIds):
  1. DELETE FROM sys_user_role WHERE user_id = ?     // 删旧关联
  2. INSERT INTO sys_user_role (user_id, role_id)    // 插新关联（循环）
  3. userPermissionService.clearUserPermCache(userId) // 清缓存
  // 步骤 2 失败 → 步骤 1 也回滚，保证原子性
```

**N+1 问题：** `toVO()` 为每个用户单独查角色，列表 20 条 = 21 条 SQL。生产优化：批量查询后 Map 聚合。

### 7. AOP 操作日志（OperationLogAspect）

**AOP 核心术语速记：**
- **Aspect**：切面类（本类）
- **JoinPoint**：程序执行点（方法调用）
- **Pointcut**：拦截规则（`@annotation(operationLog)`）
- **Advice**：执行的代码（@Around 环绕通知）
- **Weaving**：织入过程（Spring 动态代理 JDK/CGLIB）

**为什么用 @Around？**
@Around 可以在方法前后都做处理，能捕获返回值和异常。@AfterReturning 只处理成功，@AfterThrowing 只处理异常，需要两种情况都用 @Around。

**日志不影响主流程：**
`saveLog()` 用 try-catch 包裹，日志写入失败只记录 WARN，主业务不受影响。企业进阶：改为 @Async + 线程池异步写入。

---

## 面试题延伸

1. **JWT vs Session 核心差异？**
   - JWT 无状态：服务端不存储，易水平扩展
   - JWT 自包含：Token 中有用户信息，不用每次查 DB
   - JWT 不可撤回：签发后无法主动失效（除非黑名单）
   - Session 可控：服务端随时销毁，但扩展需共享存储

2. **为什么用户不存在和密码错误返回同一个错误码？**
   安全规范：防止用户名枚举攻击。不能通过错误信息判断用户名是否存在。

3. **Access Token 退出后还有效怎么办？**
   JWT 无状态的代价。解决方案：Access Token 设短（15 分钟），退出后最多 15 分钟自动失效。如需立即失效，引入 Token 黑名单（存 Redis SET + TTL）。

4. **@Transactional(readOnly=true) 能提升性能吗？**
   对 MySQL InnoDB：不开启写事务，跳过 undo log。对读写分离架构：可路由到从库。

5. **Spring AOP 两种代理方式？**
   JDK 动态代理（目标类有接口，InvocationHandler）vs CGLIB（继承目标类创建子类）。Spring Boot 默认 CGLIB。

6. **@Around 中为什么必须 return pjp.proceed()？**
   不 return 原始返回值 → Controller 收到 null → 前端看到空响应。@Around 切面必须透传返回值。

7. **权限变更后如何立即生效？**
   修改 DB → 调用 `PermissionCacheService.refreshCache()` + `UserPermissionService.clearUserPermCache(userId)` → 下次请求缓存 miss，从 DB 重新加载。企业实践：MQ 消息广播所有节点刷新。

8. **Filter 层异常为什么 @RestControllerAdvice 管不到？**
   Filter Chain 在 DispatcherServlet 之前执行。@ExceptionHandler 只能处理 Controller 层抛出的异常。Filter 层需要 AuthenticationEntryPoint（401）和 AccessDeniedHandler（403）。

---

## 练习

1. **Token 刷新流程测试**：登录后用返回的 refreshToken 调 `/api/v1/auth/refresh`，验证返回新的双 Token
2. **权限热更新验证**：启动应用 → 用 admin 登录 → 在 H2 console 删除 admin 的 user:list 权限 → 刷新缓存 → 再次访问用户列表，验证 403
3. **AOP 日志验证**：创建用户后查 `sys_operation_log` 表，确认操作人、模块、动作、参数 JSON、耗时都正确记录
4. **事务回滚验证**：在 assignRoles 中人为制造异常（如插入不存在的 roleId），确认旧角色关联也回滚
5. **N+1 优化**：将 UserService.toVO() 的角色查询改为批量查询，对比 SQL 数量变化
