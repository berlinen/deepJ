# Spring Security · 模块五：Security + JWT（面试）

来源：`learning/spring/TARGET.md` 模块五。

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

