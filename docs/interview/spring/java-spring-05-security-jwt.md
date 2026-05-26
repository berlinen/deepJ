# Spring Security · 模块五：Security + JWT（面试）

来源：`learning/spring/TARGET.md` 模块五。

> **RBAC 项目关联**：项目中的 `SecurityConfig` 是本模块的落地代码。
> - `BCryptPasswordEncoder`：密码加密存储（面试题 1 的 PasswordEncoder）
> - `SessionCreationPolicy.STATELESS`：JWT 无状态认证（面试题 2）
> - `csrf.disable()`：因为用 Token 而非 Cookie（面试题 4）
> - `requestMatchers("/api/v1/auth/**").permitAll()`：登录接口不需要 Token
> 后续模块会加入 JwtAuthenticationFilter 和 DynamicAuthorizationManager（面试题 5）

---

## 1. Spring Security 认证流程是什么？

**答要点：**

- 认证过滤器（如 `UsernamePasswordAuthenticationFilter`）提取凭证
- `AuthenticationManager` 调度认证
- `UserDetailsService` 加载用户
- `PasswordEncoder` 校验密码
- 成功后把 `Authentication` 放入 `SecurityContext`

---

## 2. JWT vs Session？优缺点？

**答要点：**

- **Session**：服务端存状态，天然可控；但水平扩展要解决粘性/共享存储。
- **JWT**：自包含 token，服务端无状态易扩展；但撤销难、泄漏风险更高、token 变大带宽成本。
- 企业实践：Access Token 短期 + Refresh Token 长期；必要时配合黑名单/版本号实现可控失效。

---

## 3. `@PreAuthorize` vs `@Secured`？

**答要点：**

- `@PreAuthorize`：SpEL 表达式更强（角色/权限/参数判断），常用。
- `@Secured`：语法更简单（角色字符串），表达力弱一些。

---

## 4. CSRF 原理？REST API 为什么常关？

**答要点：**

- CSRF 主要针对**基于 Cookie 的浏览器会话**（自动携带凭证）。
- 若 API 采用 **Bearer Token** 且不依赖 Cookie，通常可关闭 CSRF；但仍需防 XSS、token 泄漏、重放等。

---

## 5. 动态权限控制（权限从 DB 加载）怎么做？

**答要点：**

- 请求到来时根据 URL/方法匹配出所需权限（可自定义 `FilterInvocationSecurityMetadataSource`）。
- 决策时比较用户权限集合（自定义 `AccessDecisionManager` / voter）。
- 权限热更新：缓存 + 失效机制，避免每次都打 DB。

---

## 6. 追问方向

- **SecurityFilterChain 的执行顺序**：请求 → Filter 链（CorsFilter → CsrfFilter → JwtFilter → AuthorizationFilter） → Controller
- **AuthenticationEntryPoint vs AccessDeniedHandler**：前者处理未认证（401），后者处理无权限（403）；注意 Filter 层的异常不走 @ExceptionHandler
- **JWT 的签名算法选择**：HMAC（对称，HS256）简单但密钥管理难；RSA（非对称，RS256）适合微服务公钥分发
- **Refresh Token 的安全存储**：建议存 Redis 而非 Cookie，支持主动失效（踢人下线）

> **面试加分回答**："RBAC 项目用 SecurityFilterChain 定义认证规则，
> JwtAuthenticationFilter 解析 Token 注入 SecurityContext，
> DynamicAuthorizationManager 从 DB + Redis 动态加载权限映射，
> 整条链路覆盖了从认证到授权的完整流程。"

