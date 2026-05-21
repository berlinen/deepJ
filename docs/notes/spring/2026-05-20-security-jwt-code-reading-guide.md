# Spring Security + JWT 代码阅读与学习指南

> 对应代码：`learning/spring/src/main/java/learning/spring/security/**`
> 对应测试：`learning/spring/src/test/java/learning/spring/security/**`

这份文档不是 API 说明书，而是告诉你：该按什么顺序看代码、每一步要理解什么、怎么看测试、面试怎么讲、下一步怎么扩展到真实 RBAC 项目。

---

## 1. 先搞清楚需求背景

企业后台系统不能让任何人直接访问业务接口。比如 RBAC 系统中：

- 匿名用户不能访问 `/api/v1/secure/me`。
- 用户必须先登录，拿到 token。
- 后续请求必须带上 `Authorization: Bearer <accessToken>`。
- 服务端要能从 token 中识别当前用户是谁、拥有哪些权限。

所以这一版代码做的是模块五的最小闭环：

```text
登录账号密码
  -> 生成 Access Token + Refresh Token
  -> 请求受保护接口
  -> JwtAuthenticationFilter 解析 token
  -> 写入 SecurityContext
  -> @PreAuthorize 判断权限
  -> Controller 返回当前用户信息
```

这一阶段先用内存用户，不接数据库。原因是学习顺序要正确：先理解认证链路，再把用户、角色、权限换成数据库动态查询。

---

## 2. 推荐阅读顺序

不要从配置类开始乱跳，按请求链路看。

### 第一步：先看测试，看系统行为

先看：

- `learning/spring/src/test/java/learning/spring/security/auth/AuthControllerSecurityIntegrationTest.java`
- `learning/spring/src/test/java/learning/spring/security/jwt/JwtTokenServiceTest.java`

重点看这些测试方法：

```java
loginIssuesAccessAndRefreshTokens()
secureEndpointRequiresBearerTokenAndReadsSecurityContext()
secureEndpointRejectsAnonymousRequest()
loginRejectsWrongPassword()
refreshTokenCanIssueNewTokenPair()
```

你要先回答：

1. 正确账号密码登录后返回了什么？
2. 不带 token 访问受保护接口为什么是 401？
3. 带 token 后，Controller 怎么知道当前用户名是 `admin`？
4. Refresh Token 和 Access Token 的用途有什么不同？

能回答这四个问题，再看生产代码。

---

### 第二步：看登录入口 `AuthController`

路径：

```text
learning/spring/src/main/java/learning/spring/security/auth/AuthController.java
```

它只做两件事：

- `/auth/login`：接收用户名密码。
- `/auth/refresh`：接收 refresh token，换新 token。

注意 Controller 不写认证逻辑，只委托给 `AuthService`。这是企业分层的基本要求：

```text
Controller：参数校验、路由、响应格式
Service：业务规则
Security Filter：请求级认证
JWT Service：token 算法细节
```

不要把密码校验、token 签名、权限判断全塞进 Controller。

---

### 第三步：看业务编排 `AuthService`

路径：

```text
learning/spring/src/main/java/learning/spring/security/auth/AuthService.java
```

核心流程：

```text
login()
  -> loadUser(username)
  -> passwordEncoder.matches(rawPassword, encodedPassword)
  -> issueTokens(user, now)
```

这里要重点理解两点。

第一，密码不能明文比较：

```java
passwordEncoder.matches(request.password(), user.getPassword())
```

`LearningUserDetailsService` 中保存的是 BCrypt 加密后的密码。BCrypt 自带 salt，同一个密码多次加密结果也不同。

第二，登录失败统一返回 `bad credentials`，不要告诉前端“用户名不存在”还是“密码错误”。这是安全实践，避免攻击者枚举账号。

---

### 第四步：看用户加载 `LearningUserDetailsService`

路径：

```text
learning/spring/src/main/java/learning/spring/security/auth/LearningUserDetailsService.java
```

这里现在是内存用户：

```text
admin   / admin123 -> USER_READ, ROLE_ADMIN
auditor / audit123 -> USER_READ
```

这只是学习版本。真实 RBAC 项目中，这个类会替换为：

```text
根据 username 查 sys_user
  -> 查 user_role
  -> 查 role_permission
  -> 组装 UserDetails
```

所以你现在不要纠结“为什么用户写死”，它是为了先把 Spring Security 认证链路讲清楚。

---

### 第五步：重点看 JWT 核心 `JwtTokenService`

路径：

```text
learning/spring/src/main/java/learning/spring/security/jwt/JwtTokenService.java
```

这是本次最值得细看的类。

JWT 是三段式：

```text
base64Url(header).base64Url(payload).signature
```

代码中对应：

```java
String signingInput = encode(writeJson(header)) + "." + encode(writeJson(payload));
return signingInput + "." + sign(signingInput);
```

你要理解：

- `header`：说明算法是 `HS256`。
- `payload`：放用户名、权限、token 类型、签发时间、过期时间。
- `signature`：服务端用 secret 对前两段签名，防篡改。

注意：JWT 不是加密。payload 只是 Base64Url 编码，别人能解出来看。所以 token 里不要放密码、手机号、身份证、银行卡等敏感信息。

验证 token 时做了三件事：

```text
1. 检查是不是三段式
2. 重新计算签名，比较是否一致
3. 检查 exp 是否过期
```

对应代码：

```java
if (parts.length != 3) { ... }
if (!constantTimeEquals(expectedSignature, parts[2])) { ... }
if (!expiresAt.isAfter(now)) { ... }
```

这里还用了 `constantTimeEquals`。它的意义是减少时序攻击风险，避免字符串比较在不同位置失败时耗时不同。

---

### 第六步：看请求过滤器 `JwtAuthenticationFilter`

路径：

```text
learning/spring/src/main/java/learning/spring/security/jwt/JwtAuthenticationFilter.java
```

这个类是认证链路的核心。

每次请求进来，它会：

```text
1. 从 Authorization 请求头里取 Bearer token
2. 调用 JwtTokenService 解析并验证 token
3. 检查 token 类型必须是 ACCESS
4. 创建 UsernamePasswordAuthenticationToken
5. 写入 SecurityContextHolder
```

最关键的是这行：

```java
SecurityContextHolder.getContext().setAuthentication(authentication);
```

写进去以后，后面的 Controller 和 `@PreAuthorize` 才知道当前用户是谁、有什么权限。

你要把这句话背下来：

> Spring Security 的认证结果最终要落到 `SecurityContext`，否则后续授权判断没有身份来源。

---

### 第七步：看安全配置 `SecurityConfig`

路径：

```text
learning/spring/src/main/java/learning/spring/security/config/SecurityConfig.java
```

它配置的是“哪些接口放行、哪些接口要登录、过滤器放在哪里”。

重点配置：

```java
.csrf(AbstractHttpConfigurer::disable)
.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
.authorizeHttpRequests(authorize -> authorize
        .requestMatchers("/auth/login", "/auth/refresh", "/hello", "/api/v1/users/**").permitAll()
        .anyRequest().authenticated())
.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
```

含义：

- 关闭 CSRF：因为这里是 Bearer Token 的无状态 REST API，不依赖 Cookie Session。
- 关闭 Session：服务端不保存登录状态，每次请求靠 token 证明身份。
- 登录和刷新接口放行。
- 其他接口必须认证。
- JWT 过滤器放在用户名密码过滤器之前。

---

### 第八步：看受保护接口 `SecureProfileController`

路径：

```text
learning/spring/src/main/java/learning/spring/security/api/SecureProfileController.java
```

接口：

```text
GET /api/v1/secure/me
```

它有权限注解：

```java
@PreAuthorize("hasAuthority('USER_READ')")
```

这说明当前用户必须有 `USER_READ` 权限。

方法参数里直接拿 `Authentication`：

```java
public ApiResult<ProfileResponse> me(Authentication authentication)
```

这个 `Authentication` 就是前面 `JwtAuthenticationFilter` 放进 `SecurityContext` 的对象。

---

## 3. 你应该怎么调试

建议按这个顺序打断点：

1. `AuthController#login`
2. `AuthService#login`
3. `JwtTokenService#createToken`
4. `SecurityConfig#securityFilterChain`
5. `JwtAuthenticationFilter#doFilterInternal`
6. `JwtTokenService#parseAndValidate`
7. `SecureProfileController#me`

调试场景：

```text
先请求 /auth/login
拿到 accessToken
再请求 /api/v1/secure/me
请求头加 Authorization: Bearer <accessToken>
```

观察重点：

- 登录请求是否经过 `JwtAuthenticationFilter`？
- token 的 payload 里有哪些字段？
- 第二次请求时 `SecurityContextHolder` 什么时候有值？
- `@PreAuthorize` 是在 Controller 方法执行前还是执行后判断？

---

## 4. 企业实践对照

当前学习版和生产版差异如下：

| 点 | 当前学习版 | 企业生产版 |
|---|---|---|
| 用户来源 | 内存 Map | MySQL 用户表 |
| 权限来源 | 写死在 UserDetails | RBAC 动态查询 |
| JWT secret | 代码默认值 | 环境变量 / 配置中心 / KMS |
| Refresh Token | 只校验签名和过期 | 存储 jti，支持撤销 |
| Token 失效 | 等过期 | 黑名单 / token version / 会话表 |
| 审计日志 | 暂无 | 登录日志、失败次数、IP、设备 |
| 限流 | 暂无 | 登录接口限流、防暴力破解 |

所以这版代码不是最终 RBAC 安全方案，而是认证链路骨架。

---

## 5. 面试怎么讲

### 问：Spring Security 认证流程是什么？

可以这样答：

请求进入过滤器链，认证过滤器从请求中提取凭证。传统登录是用户名密码，JWT 场景是从 `Authorization` 头提取 Bearer Token。验证通过后构造 `Authentication`，放入 `SecurityContextHolder`。后续授权逻辑和业务代码都基于 `SecurityContext` 获取当前用户身份。

### 问：JWT 和 Session 有什么区别？

可以这样答：

Session 是服务端保存状态，控制力强，可以主动失效，但分布式场景要共享 Session。JWT 是客户端携带状态，服务端只验签，扩展性好，但撤销困难，泄漏后风险更高。因此企业常用短期 Access Token 加长期 Refresh Token，并配合黑名单或 token version。

### 问：为什么 Refresh Token 和 Access Token 要分开？

可以这样答：

Access Token 高频携带，请求每个业务接口，生命周期要短，泄漏后损失可控。Refresh Token 只用于换新 Access Token，生命周期较长，必须更严格保护，生产环境通常要存储服务端状态，支持主动撤销。

### 问：为什么同样是 token，还要区分 ACCESS 和 REFRESH？

可以这样答：

如果 Refresh Token 也能访问业务接口，泄漏后的风险会变大。代码中通过 `JwtTokenType` 区分用途，`JwtAuthenticationFilter` 只接受 `ACCESS`，`AuthService#refresh` 只接受 `REFRESH`。

---

## 6. 常见坑

1. 把 JWT 当加密用：错误。JWT payload 可读，不能放敏感信息。
2. token 永不过期：错误。必须有 `exp`。
3. Refresh Token 不可撤销：生产不可接受，至少要有 jti 黑名单或会话表。
4. 把权限长期写进 token：权限变更后可能不生效，要考虑权限版本号或服务端动态校验。
5. 只做认证不做授权：知道你是谁不等于你能访问所有接口。
6. 登录错误提示太细：不要暴露“用户名不存在”这种枚举信息。

---

## 7. 动手练习

按顺序做，不要跳。

### 练习一：解码 JWT

登录后拿到 accessToken，把中间 payload 部分 Base64Url 解码，观察：

```text
sub
authorities
typ
iat
exp
```

回答：为什么 payload 里不能放密码？

### 练习二：新增 ADMIN 接口

新增：

```text
GET /api/v1/secure/admin
```

要求：

```java
@PreAuthorize("hasRole('ADMIN')")
```

然后写测试：

- `admin` 能访问。
- `auditor` 不能访问。

### 练习三：配置化 JWT 密钥

把 `JwtTokenService` 的默认 secret 改成配置读取：

```text
learning.security.jwt.secret
learning.security.jwt.access-token-ttl
learning.security.jwt.refresh-token-ttl
```

要求：生产环境不允许使用默认密钥。

### 练习四：Refresh Token 黑名单

给 Refresh Token 增加 `jti`，用内存 Map 模拟：

```text
jti -> expiresAt
```

实现登出接口：

```text
POST /auth/logout
```

登出后 refresh token 不能再换新 access token。

---

## 8. 下一阶段：接入 RBAC 项目

当你能完整讲清楚这版代码后，再进入 RBAC 项目：

```text
projects/rbac-system
```

下一步要做：

1. 建表：`sys_user`、`sys_role`、`sys_permission`、`sys_user_role`、`sys_role_permission`。
2. 用 MyBatis-Plus 查询用户和权限。
3. 替换 `LearningUserDetailsService`。
4. 实现 URL 到权限的动态映射。
5. 权限变更后支持缓存失效或热更新。

真正的大厂面试重点不只是“会生成 JWT”，而是你能不能讲清楚：

```text
认证怎么做
授权怎么做
权限怎么动态变更
token 怎么撤销
分布式环境怎么保证安全和性能
```

