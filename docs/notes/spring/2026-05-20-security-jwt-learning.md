# Spring Security + JWT 认证链路最小闭环

## 需求背景

RBAC、商城、秒杀等企业系统都不能把接口直接暴露给匿名用户。模块五先不急着接数据库，先把认证链路跑通：登录校验账号密码，签发短期 Access Token 和长期 Refresh Token，请求接口时由过滤器解析 Bearer Token，并把用户身份放入 `SecurityContext`。

## 架构思路

- `AuthController`：提供 `/auth/login` 和 `/auth/refresh`。
- `AuthService`：校验密码、签发 token，后续可替换为数据库用户服务。
- `JwtTokenService`：用 JDK `Mac` 实现 HMAC-SHA256 签名，便于理解 JWT 三段式结构。
- `JwtAuthenticationFilter`：每次请求解析 `Authorization: Bearer <token>`，构造 `Authentication`。
- `SecurityConfig`：关闭 Session 和 CSRF，配置无状态认证链路。
- `SecureProfileController`：提供 `/api/v1/secure/me` 验证认证结果。

## 代码路径

- JWT 核心：`learning/spring/src/main/java/learning/spring/security/jwt/JwtTokenService.java`
- 认证接口：`learning/spring/src/main/java/learning/spring/security/auth/AuthController.java`
- 过滤器：`learning/spring/src/main/java/learning/spring/security/jwt/JwtAuthenticationFilter.java`
- 安全配置：`learning/spring/src/main/java/learning/spring/security/config/SecurityConfig.java`
- 受保护接口：`learning/spring/src/main/java/learning/spring/security/api/SecureProfileController.java`
- 单元测试：`learning/spring/src/test/java/learning/spring/security/jwt/JwtTokenServiceTest.java`
- 集成测试：`learning/spring/src/test/java/learning/spring/security/auth/AuthControllerSecurityIntegrationTest.java`

## 原理解释

JWT 本质不是加密，而是签名。服务端把 header 和 payload 做 Base64Url 编码，再用密钥生成签名。客户端能看到 payload，所以不要放密码、身份证、手机号等敏感信息。服务端验证时重新计算签名，只要签名不一致或 `exp` 过期，就拒绝请求。

Spring Security 的关键点是 `SecurityContext`。过滤器解析 token 后创建 `UsernamePasswordAuthenticationToken`，后续 controller、`@PreAuthorize`、审计日志都从当前线程的 `SecurityContextHolder` 读取登录人。

## 企业实践

- Access Token 要短期，Refresh Token 要可撤销，生产环境通常配合 Redis 黑名单、token version 或设备会话表。
- 密钥不能写死在代码里，应来自环境变量、配置中心或 KMS。
- REST API 使用 Bearer Token 且不依赖 Cookie 时通常关闭 CSRF，但必须继续防 XSS、重放和 token 泄漏。
- 权限不要只放在 token 里长期信任，权限变更频繁时应结合缓存版本号或服务端动态权限校验。

## 面试追问

1. JWT 为什么不能存敏感信息？
2. Access Token 和 Refresh Token 为什么要分开？
3. `SecurityContextHolder` 默认为什么能在线程内保存登录态？
4. 为什么无状态 API 通常关闭 Session？
5. 如果用户被禁用，已经签发的 JWT 如何立刻失效？

## 练习

1. 把 JWT secret 改成 `@ConfigurationProperties` 读取，禁止默认密钥进入生产环境。
2. 给 Refresh Token 增加 `jti`，用内存 Map 模拟黑名单撤销。
3. 在 `/api/v1/secure/admin` 上增加 `@PreAuthorize("hasRole('ADMIN')")`，分别用 `admin` 和 `auditor` 测试。
4. 下一步接入 `projects/rbac-system`，把内存用户替换成数据库用户和权限表。
