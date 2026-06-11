# RBAC 项目 · 第 4 步：Spring Security + JWT 认证

> 日期：2026-06-01
> 项目：`projects/rbac-system`
> 范围：SecurityConfig、JwtUtils、JwtAuthenticationFilter、401/403 处理器、AuthService、AuthController、DynamicAuthorizationManager

---

## 一、请求安全链路

```
客户端请求 → SecurityFilterChain
  ① CSRF（禁用）→ ② JwtFilter（解析 Token）→ ③ AuthorizationManager（动态鉴权）→ ④ 放行/401/403
```

---

## 二、SecurityConfig — 安全总配置

### 关键配置

| 配置 | 原因 |
|------|------|
| CSRF 禁用 | JWT 在 Header 传，不受 CSRF 攻击影响 |
| SessionCreationPolicy.STATELESS | 不用 Session，每个请求自带 JWT |
| permitAll: /h2-console/**, /api/v1/auth/** | 登录注册不需要 Token |
| anyRequest().access(dynamicAuthorizationManager) | 从数据库动态读取 URL→权限映射 |
| addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class) | JWT Filter 必须在表单登录 Filter 之前 |
| EntryPoint(401) + DeniedHandler(403) | **Filter 层异常 @RestControllerAdvice 管不到** |

### @EnableMethodSecurity vs @EnableGlobalMethodSecurity
- 新版（Spring Security 6）：`@EnableMethodSecurity` → 推荐
- 旧版：`@EnableGlobalMethodSecurity(prePostEnabled=true)` → deprecated

### BCrypt 密码
- 自动加盐，同一密码每次编码不同
- 验证：`passwordEncoder.matches(明文, 哈希)`
- 比 MD5 安全：防彩虹表攻击

---

## 三、JwtUtils — JWT 工具

### JWT 结构
```
Header（算法+类型）. Payload（sub/userId, username, roles, type, iat, exp）. Signature（防篡改）
```

### 双 Token 机制

| Token | 格式 | 有效期 | 用途 |
|-------|------|--------|------|
| Access Token | JWT | 15 分钟 | 每次请求携带 |
| Refresh Token | UUID | 7 天 | 存 Redis，换新的 Access Token |

**为什么 Refresh Token 不做成 JWT？**
→ JWT 签发后无法撤回，Refresh Token 需要能主动失效（踢人下线），存 Redis 直接 DEL 即可。

### 签名密钥
- HS256 要求 ≥ 32 字节
- HS256 对称加密（单体够用），RS256 非对称加密（微服务更安全）
- 生产环境通过环境变量注入，不能硬编码

---

## 四、JwtAuthenticationFilter — 核心过滤器

### 流程
```
请求 → 取 Authorization Header → "Bearer xxx"
  → validateToken（签名+过期）
  → parseToken 提取 Claims（userId, username, roles）
  → 构建 UsernamePasswordAuthenticationToken(userId, null, authorities)
  → SecurityContextHolder.setAuthentication(auth)
  → 放行
```

### 关键点
- **不查数据库**：JWT 自包含用户信息，减少 DB 压力
- **代价**：Token 签发后权限变更不立即生效
- **OncePerRequestFilter**：保证 forward/include 场景只执行一次

---

## 五、401 / 403 处理器

| 场景 | 处理器 | HTTP 状态 |
|------|--------|----------|
| 没带 Token / Token 过期 | JwtAuthenticationEntryPoint | 401 |
| 带了有效 Token 但权限不够 | JwtAccessDeniedHandler | 403 |

**为什么不用 @RestControllerAdvice？**
→ Filter 在 DispatcherServlet 之前执行，异常没进入 MVC 容器。

---

## 六、AuthService — 登录/刷新/退出

### 登录 5 步
```
1. 查用户（username）
2. 验密码（统一错误信息，防用户名枚举攻击）
3. 检查状态（disabled → 拒绝）
4. 查角色（写入 Token）
5. 生成双 Token + 存 Redis 双向索引
```

### Redis 双向索引
```
正向: rbac:refresh_token:{userId}       → refreshToken
反向: rbac:refresh_token_lookup:{token} → userId
```
→ 刷新时客户端传 refreshToken，反向索引 O(1) 查到 userId

### 刷新 Token
```
1. 反向查找 token → userId
2. 正向校验 userId → token（确认匹配）
3. 查用户 + 角色
4. 生成新双 Token（都更新，防 Refresh Token 重放）
5. 删旧反向索引 + 存新 Token
```

### 退出
- 删 Redis 双向索引 → Refresh Token 立即失效
- Access Token 在过期前（≤15 分钟）仍有效（JWT 无状态的代价）

---

## 七、AuthController — 认证 API

| 接口 | 方法 | 需认证 | 说明 |
|------|------|--------|------|
| /api/v1/auth/login | POST | ❌ | 登录 |
| /api/v1/auth/refresh | POST | ❌ | 刷新 |
| /api/v1/auth/logout | POST | ✅ | 退出 |

### 获取当前用户
```java
Authentication auth = SecurityContextHolder.getContext().getAuthentication();
Long userId = (Long) auth.getPrincipal();  // JwtFilter 中设的 principal = userId
```

---

## 八、DynamicAuthorizationManager — 动态 RBAC

### 鉴权 4 步
```
1. 提取 method + uri
2. 查 URL 需要哪些权限（PermissionCacheService）
   - 不在权限表 → 只需认证（.authenticated()）
3. 提取 userId
4. 查用户权限，判断 用户权限 ∩ 所需权限 ≠ ∅
```

### 静态 vs 动态鉴权
| | 静态 | 动态 |
|---|---|---|
| 写法 | `.requestMatchers("/users").hasAuthority("user:list")` | `anyRequest().access(dynamicManager)` |
| 缺点 | 新增接口改代码 + 重启 | 改数据库即可生效 |

---

## 九、面试高频题清单

1. **JWT 的三段结构分别是什么？能防篡改还是加密？**
2. **为什么 Refresh Token 不用 JWT 而用 UUID？**
3. **CSRF 是什么？为什么 JWT 场景可以禁用？**
4. **Filter 层异常为什么 @RestControllerAdvice 管不到？**
5. **BCrypt 和 MD5 的区别？为什么要自动加盐？**
6. **JWT 无状态的优势和代价分别是什么？**
7. **Redis 双向索引的设计思路？为什么不用 Hash？**
8. **动态 RBAC 和静态 RBAC 的区别？什么场景用哪个？**
