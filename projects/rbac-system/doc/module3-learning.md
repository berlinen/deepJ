# RBAC 项目模块三 — JWT 认证体系学习笔记

> 对应 TARGET.md 的"模块三：JWT 认证体系（第 6-10 天）"。

---

## 需求背景

用户登录后需要一种方式在后续请求中证明身份。传统方案用 Session，但 Session 在分布式场景下需要共享存储（如 Redis），增加复杂度。JWT（JSON Web Token）是无状态方案：登录时签发 Token，后续请求携带 Token 即可认证，服务端不需要存储会话。

本模块实现完整的 JWT 认证链路：登录 → Token 签发 → 请求认证 → Token 刷新 → 退出。

---

## 架构思路

```
认证流程全景图：

客户端                    服务端
  │                        │
  ├── POST /auth/login ──→ │ 1. 查用户 + 验密码
  │                        │ 2. 生成 Access Token + Refresh Token
  │←── {accessToken,      │ 3. Refresh Token 存 Redis
  │     refreshToken} ─────│
  │                        │
  ├── GET /api/users ─────→│ 4. JwtFilter 拦截，解析 Token
  │   Header: Bearer xxx   │ 5. 构建 Authentication 注入 SecurityContext
  │←── 200 + 数据 ─────────│ 6. Controller 正常处理
  │                        │
  ├── POST /auth/refresh ─→│ 7. 验证 Refresh Token
  │←── {新 accessToken} ───│ 8. 生成新双 Token
  │                        │
  ├── POST /auth/logout ──→│ 9. 删除 Refresh Token
  │←── 200 ────────────────│
```

各组件职责：

| 组件 | 层 | 职责 |
|------|----|------|
| JwtUtils | 工具层 | Token 生成/解析/验证，密钥管理 |
| JwtAuthenticationFilter | Filter 层 | 拦截请求，解析 Bearer Token，注入 SecurityContext |
| JwtAuthenticationEntryPoint | Filter 层 | 处理未认证（401）异常，返回 JSON |
| JwtAccessDeniedHandler | Filter 层 | 处理无权限（403）异常，返回 JSON |
| AuthService | Service 层 | 登录/刷新/退出业务逻辑 |
| AuthController | Controller 层 | RESTful API 入口 |
| LoginRequest/LoginResponse/RefreshRequest | DTO 层 | 请求/响应数据传输对象 |
| SecurityConfig | 配置层 | 注册 Filter + EntryPoint + AccessDeniedHandler |

---

## 代码路径

所有路径相对于项目根目录 `projects/rbac-system/`：

| 文件 | 说明 |
|------|------|
| `src/main/java/.../security/JwtUtils.java` | JWT 生成/解析/验证工具类 |
| `src/main/java/.../security/JwtAuthenticationFilter.java` | OncePerRequestFilter，解析 Token 注入 SecurityContext |
| `src/main/java/.../security/JwtAuthenticationEntryPoint.java` | Filter 层 401 异常处理 |
| `src/main/java/.../security/JwtAccessDeniedHandler.java` | Filter 层 403 异常处理 |
| `src/main/java/.../service/AuthService.java` | 登录/刷新/退出业务逻辑 |
| `src/main/java/.../controller/AuthController.java` | 认证 REST API |
| `src/main/java/.../dto/LoginRequest.java` | 登录请求 DTO |
| `src/main/java/.../dto/LoginResponse.java` | 登录响应 DTO（双 Token） |
| `src/main/java/.../dto/RefreshRequest.java` | 刷新 Token 请求 DTO |
| `src/main/java/.../config/SecurityConfig.java` | 安全配置（模块三更新） |
| `src/main/resources/application.yml` | JWT 配置（secret/expire） |
| `src/test/java/.../security/JwtUtilsTest.java` | JwtUtils 单元测试（11 项） |
| `src/test/java/.../controller/AuthControllerTest.java` | AuthController 集成测试（8 项） |

---

## 核心原理

### 1. JWT 结构与安全

JWT 由三段 `Header.Payload.Signature` 组成，用 `.` 分隔：

```
eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwidXNlcm5hbWUiOiJhZG1pbiJ9.SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c
│          Header          │              Payload              │        Signature        │
```

- **Header**（Base64 编码）：`{"alg":"HS256","typ":"JWT"}`
- **Payload**（Base64 编码）：自定义声明（sub, username, roles, type, iat, exp）
- **Signature**：`HMACSHA256(base64(header) + "." + base64(payload), secret)`

**关键理解**：
- Base64 是编码（非加密），任何人都能解码 Payload。**不要在 Payload 里放密码等敏感信息。**
- Signature 是防篡改的：改了 Payload 后签名对不上，validateToken 返回 false。
- JWT 不能加密内容，只能保证不被篡改。

**面试追问**：JWT 和 JWE 的区别？→ JWT 是签名（防篡改），JWE 是加密（防查看）。一般用 JWT 签名就够了，需要加密用 JWE。

### 2. 双 Token 机制

| | Access Token | Refresh Token |
|---|---|---|
| **格式** | JWT | UUID |
| **有效期** | 15 分钟 | 7 天 |
| **携带信息** | userId, username, roles | 无（只是一个随机字符串） |
| **存储位置** | 客户端内存 | 客户端内存 + 服务端 Redis |
| **用途** | 每次请求携带认证 | 过期后换取新 Access Token |
| **能否主动失效** | 否（JWT 签发后无法撤回） | 是（删除 Redis 中的记录即可） |

**为什么 Refresh Token 不做成 JWT？**
- Refresh Token 的核心需求是"可控失效"（踢人下线、修改密码后失效）。
- UUID 存 Redis，删掉就失效；JWT 签发后无法撤回。
- Access Token 短期有效，泄露影响有限；Refresh Token 长期有效，必须可控。

**面试追问**：退出登录后 Access Token 还能用怎么办？→ JWT 无状态的代价。解决方案：
1. Access Token 有效期设短（15 分钟），退出后最多 15 分钟自动失效。
2. 如果需要立即失效，引入 Token 黑名单（存 Redis，Filter 检查）。

### 3. OncePerRequestFilter 为什么不是 GenericFilterBean

Spring 的 Filter 可能被 forward/include 多次调用。`OncePerRequestFilter` 保证每个请求只执行一次。

```
请求进入 → FilterChain
  ├── Filter A（可能 forward）
  │     └── forward → FilterChain（GenericFilterBean 会再次执行）
  │           └── Filter A 再次执行 ❌
  └── OncePerRequestFilter → 无论 forward 多少次，只执行一次 ✅
```

**面试追问**：什么场景会 forward？→ Spring MVC 的视图转发、错误页面跳转、Security 的 RequestCacheAwareFilter。

### 4. Filter 层异常处理 vs @RestControllerAdvice

这是模块二遗留下来的重要问题：

```
请求到达
  ├── Filter 层（Spring Security）
  │     ├── JwtAuthenticationFilter → 解析 Token
  │     ├── AuthenticationEntryPoint → 401 异常（这里！）
  │     └── AccessDeniedHandler → 403 异常（这里！）
  │
  ├── DispatcherServlet
  │
  └── Controller 层
        └── @RestControllerAdvice → 捕获 Controller 层异常（管不到 Filter 层）
```

**核心理解**：Filter 在 Controller 之前执行，Filter 层的异常不会进入 DispatcherServlet，所以 @ExceptionHandler 捕获不到。

| 异常 | 发生层 | 处理方式 |
|------|--------|----------|
| 用户不存在/密码错误 | Service 层 | GlobalExceptionHandler → HTTP 200 + code=1005 |
| @Valid 校验失败 | Controller 层 | GlobalExceptionHandler → HTTP 400 |
| 未携带 Token 访问受保护接口 | Filter 层 | JwtAuthenticationEntryPoint → HTTP 401 |
| 权限不足 | Filter 层 | JwtAccessDeniedHandler → HTTP 403 |
| @PreAuthorize 校验失败 | Filter 层 | JwtAccessDeniedHandler → HTTP 403 |

### 5. SecurityContext 与认证对象

JwtAuthenticationFilter 构建 `UsernamePasswordAuthenticationToken` 并注入 `SecurityContextHolder`：

```java
// principal = userId（Long），不是 username！
// 为什么用 userId？→ userId 是唯一标识，username 可能重复（未来需求）
UsernamePasswordAuthenticationToken auth =
    new UsernamePasswordAuthenticationToken(userId, null, authorities);

// 注入 SecurityContext，后续 Controller 可通过 @AuthenticationPrincipal 获取
SecurityContextHolder.getContext().setAuthentication(auth);
```

**三参数构造器 vs 两参数构造器**：
- 两参数 `new UsernamePasswordAuthenticationToken(principal, credentials)` → 未认证（isAuthenticated=false）
- 三参数 `new UsernamePasswordAuthenticationToken(principal, credentials, authorities)` → 已认证（isAuthenticated=true）

**SecurityContextHolder 线程安全**：
- 默认 MODE_THREADLOCAL：每个线程独立的 SecurityContext
- 异步场景需要 MODE_INHERITABLETHREADLOCAL 或 TaskDecorator 传递

### 6. 防用户名枚举攻击

```java
// 错误做法：分别提示"用户不存在"和"密码错误"
if (user == null) throw new BusinessException("用户不存在");
if (!passwordEncoder.matches(...)) throw new BusinessException("密码错误");

// 正确做法：统一错误信息
if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
    throw new BusinessException(ErrorCode.INVALID_CREDENTIALS); // "用户名或密码错误"
}
```

攻击者可以通过不同错误信息判断用户名是否存在于系统中，为进一步攻击（暴力破解密码）缩小范围。统一返回"用户名或密码错误"可以防止这种信息泄露。

### 7. JWT 签名密钥管理

```yaml
jwt:
  secret: ${JWT_SECRET:deepjava-learning-secret-key-change-me-32bytes}
```

- `${JWT_SECRET:默认值}`：优先读取环境变量 `JWT_SECRET`，不存在则用默认值
- 生产环境必须通过环境变量注入，不能硬编码在配置文件中
- 密钥长度必须 ≥ 32 字节（256 bits），HS256 算法要求，否则 `Keys.hmacShaKeyFor()` 抛异常
- **面试追问**：为什么不用 RSA 非对称加密？→ HS256 简单高效，单体应用够用；微服务场景下用 RS256，公钥分发验证、私钥签发，更安全。

---

## 数据流详解

### 登录流程（5 步）

```
1. AuthController.login(LoginRequest)
   ↓
2. AuthService.login()
   ├── 2.1 userMapper.selectOne() → 查用户
   ├── 2.2 passwordEncoder.matches() → 验密码（统一错误信息防枚举）
   ├── 2.3 user.getStatus() != 1 → 检查状态
   ├── 2.4 userMapper.selectRoleCodesByUserId() → 查角色
   ├── 2.5 jwtUtils.generateAccessToken() → 生成 Access Token（JWT）
   ├── 2.6 jwtUtils.generateRefreshToken() → 生成 Refresh Token（UUID）
   └── 2.7 refreshTokenStore.put() → 存储 Refresh Token
   ↓
3. 返回 LoginResponse(accessToken, refreshToken, "Bearer", 900)
```

### 请求认证流程

```
1. 请求到达 JwtAuthenticationFilter
   ├── resolveToken() → 从 Header 取 "Bearer xxxxx"
   ├── jwtUtils.validateToken() → 验证签名和有效期
   ├── jwtUtils.parseToken() → 提取 Claims
   ├── 构建 UsernamePasswordAuthenticationToken(principal=userId, authorities=roles)
   └── SecurityContextHolder.getContext().setAuthentication(auth)
   ↓
2. 后续 Filter/Controller 通过 SecurityContext 获取认证信息
```

### 刷新 Token 流程

```
1. AuthController.refresh(RefreshRequest)
   ↓
2. AuthService.refresh()
   ├── 遍历 refreshTokenStore 找到 userId（生产环境用 Redis 双向索引，O(1)）
   ├── 验证 refreshToken 是否匹配
   ├── 查用户状态和权限
   └── 生成新的双 Token（防止 Refresh Token 重放）
   ↓
3. 返回新 LoginResponse
```

---

## 测试要点

### JwtUtilsTest — 单元测试（11 项）

不需要 Spring 容器，直接 `new JwtUtils()` + `ReflectionTestUtils.setField()` 注入配置。

| 测试组 | 验证什么 | 关键断言 |
|--------|----------|----------|
| AccessToken 生成与解析 | Token 能正确解析出 userId/username/type | claims.getSubject()="1" |
| getUserIdFromToken | 从 Token 提取 userId | userId=42L |
| 有效 Token 验证 | validateToken 返回 true | assertTrue |
| 无效/空/篡改/过期 Token | validateToken 返回 false | assertFalse |
| Refresh Token 格式 | 32 位十六进制 | matches("[0-9a-f]{32}") |
| Refresh Token 唯一性 | 两次生成不同 | assertNotEquals |
| 配置读取 | getter 返回配置值 | getAccessTokenExpire()=900 |

### AuthControllerTest — 集成测试（8 项）

使用 MockMvc 模拟 HTTP 请求，验证完整链路。

| 测试组 | 验证什么 | 关键断言 |
|--------|----------|----------|
| admin 登录成功 | 返回双 Token | jsonPath("$.data.accessToken").isNotEmpty() |
| 错误密码 | 返回 code=1005 | jsonPath("$.code").value(1005) |
| 不存在用户 | 返回 code=1005（防枚举） | jsonPath("$.code").value(1005) |
| zhangsan 登录 | 返回双 Token | jsonPath("$.data.accessToken").isNotEmpty() |
| 不带 Token 访问 | 返回 401 | status().isUnauthorized() |
| 带有效 Token 访问 | 返回 200 | status().isOk() |
| 有效 Refresh Token 刷新 | 返回新 Token | jsonPath("$.data.accessToken").isNotEmpty() |
| 无效 Refresh Token 刷新 | 返回 code=401 | jsonPath("$.code").value(401) |

### Spring 上下文共享问题

当 `AuthControllerTest`（`@AutoConfigureMockMvc`）和 `RbacInfrastructureIntegrationTest` 同时运行时，如果注解不一致，Spring 会创建两个独立的上下文，导致 H2 内存数据库中 `data.sql` 重复执行，触发主键冲突。

**解决方案**：给 `RbacInfrastructureIntegrationTest` 也加 `@AutoConfigureMockMvc`，使两个测试共享同一 Spring 上下文。

**学习要点**：Spring Test 的上下文缓存机制——相同注解组合的测试类共享上下文，不同注解组合创建新上下文。

---

## 面试题延伸

1. **JWT vs Session** → JWT 无状态易扩展，Session 可控但需共享存储；JWT 不能主动失效（需黑名单），Session 可随时销毁
2. **双 Token 机制为什么设计成这样？** → Access Token 短期保证安全，Refresh Token 长期保证体验，存 Redis 保证可控失效
3. **JWT Payload 能放密码吗？** → 不能，Base64 编码非加密，任何人都能解码
4. **退出登录后 Token 还能用？** → JWT 无状态的代价，方案：缩短有效期 + Token 黑名单
5. **AuthenticationEntryPoint 和 @RestControllerAdvice 的区别？** → 前者处理 Filter 层异常，后者处理 Controller 层异常
6. **HS256 vs RS256？** → HS256 对称密钥，简单高效适合单体；RS256 非对称密钥，公钥验证私钥签发，适合微服务
7. **防用户名枚举攻击** → 统一返回"用户名或密码错误"，不暴露具体原因
8. **OncePerRequestFilter vs GenericFilterBean** → 前者保证每个请求只执行一次，后者可能被 forward 重复调用
9. **SecurityContext 线程安全** → 默认 ThreadLocal，异步场景需 InheritableThreadLocal 或 TaskDecorator
10. **Refresh Token 为什么是 UUID 而不是 JWT？** → UUID 可主动失效（删 Redis），JWT 签发后无法撤回

---

## 练习

1. 用 jwt.io 解码 Access Token，观察 Header、Payload、Signature 三段内容
2. 修改 `accessTokenExpire` 为 1 秒，验证过期 Token 的行为
3. 在 AuthService 中添加"修改密码后使 Refresh Token 失效"的逻辑
4. 实现简单的 Token 黑名单：退出登录时将 Access Token 的 jti（JWT ID）存入 Redis，JwtFilter 检查黑名单
5. 写一个测试验证"同用户再次登录后，旧 Refresh Token 失效"（提示：refreshTokenStore 是 userId→token 的 Map，新登录会覆盖旧 Token）

---

## 进度记录

- 2026-05-26：完成模块三（JWT 认证体系）
  - 安全层：JwtUtils（Token 生成/解析/验证）、JwtAuthenticationFilter（OncePerRequestFilter）
  - 异常处理：JwtAuthenticationEntryPoint（401）、JwtAccessDeniedHandler（403）
  - 业务层：AuthService（登录/刷新/退出）、AuthController（REST API）
  - DTO 层：LoginRequest、LoginResponse、RefreshRequest
  - 配置：SecurityConfig 更新（注册 JwtFilter + EntryPoint + AccessDeniedHandler）
  - 依赖：jjwt-api 0.12.5 + jjwt-impl + jjwt-jackson
  - 测试：11 项 JwtUtils 单元测试 + 8 项 AuthController 集成测试，全部通过
  - 修复：Spring 上下文共享问题（@AutoConfigureMockMvc 统一注解）
