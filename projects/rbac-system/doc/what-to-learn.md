# 我要学什么 — RBAC 项目学习清单

> 当前进度：模块一 & 二 & 三 & 四 & 五已完成。本文档按"必须掌握 → 面试加分 → 后续扩展"三个层次，列出你需要掌握的每一个知识点。

---

## 一、已落地的知识点（模块一 & 二 & 三 & 四 & 五，必须掌握）

### 1. Spring Boot 项目启动流程

| 学什么 | 怎么理解 | 对应代码 | 怎么验证掌握 |
|--------|----------|----------|--------------|
| `@SpringBootApplication` 是三个注解的组合 | = `@Configuration` + `@ComponentScan` + `@EnableAutoConfiguration` | `RbacSystemApplication.java` | 能说出这三个注解各自的作用 |
| Spring Boot 多环境配置 | `application.yml` + `application-dev.yml`，通过 `spring.profiles.active` 切换 | `src/main/resources/application*.yml` | 能解释 dev 用 H2、prod 用 MySQL 为什么要分开配置 |
| Maven 依赖管理 | `<parent>` 继承 Spring Boot BOM，不用手动指定版本号 | `pom.xml` | 能解释为什么不写 version 也能引入依赖 |

### 2. RBAC 数据模型设计

| 学什么 | 怎么理解 | 对应代码 | 怎么验证掌握 |
|--------|----------|----------|--------------|
| 用户-角色-权限 三层模型 | 用户 → 角色 → 权限，通过两张关联表实现多对多 | `schema.sql` 5 张表 | 能画出 5 张表的 ER 图并解释为什么需要关联表 |
| 唯一索引防重复分配 | `(user_id, role_id)` 联合唯一索引 | `schema.sql` | 能说出如果没有唯一索引会发生什么 |
| 索引策略 | `idx_status_deleted(status, is_deleted)` 覆盖索引 | `schema.sql` | 能解释什么查询会走这个索引 |
| 种子数据 | `data.sql` 插入 admin/zhangsan + 角色 + 权限 | `data.sql` | 能说明种子数据的作用和为什么测试依赖它 |

### 3. MyBatis-Plus 核心能力

| 学什么 | 怎么理解 | 对应代码 | 怎么验证掌握 |
|--------|----------|----------|--------------|
| **BaseMapper** 继承即有 CRUD | `extends BaseMapper<SysUser>` 自动拥有 insert/delete/update/select | 所有 Mapper 接口 | 能列出 BaseMapper 提供的 5 个常用方法 |
| **LambdaQueryWrapper** 类型安全查询 | `new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "admin")` | 集成测试中大量使用 | 能解释为什么比 `QueryWrapper` 好（编译期检查字段名） |
| **@TableLogic 逻辑删除** | deleteById → UPDATE SET is_deleted=1；selectById 自动追加 WHERE is_deleted=0 | `BaseEntity.java` | 能说出改写发生在 SQL 构建期，不是 AOP |
| **@Version 乐观锁** | UPDATE 时自动追加 WHERE version=?，影响行数为 0 说明冲突 | `BaseEntity.java` + `MybatisPlusConfig.java` | 能解释并发场景下两个人同时更新 version=0 会发生什么 |
| **MetaObjectHandler 自动填充** | INSERT 时填 createdAt/createdBy，UPDATE 时填 updatedAt/updatedBy | `AuditingMetaObjectHandler.java` | 能解释 strictInsertFill 和 setFieldValByName 的区别 |
| **@Select 多表联查** | 简单 SQL 用 @Select，复杂 SQL 用 XML | `UserMapper.java` | 能说出 RBAC 链路：用户 → 角色 → 权限需要关联几张表 |
| **#{} vs ${}** | #{} 预编译安全，${} 字符串替换有注入风险 | `UserMapper.java` | 能说出唯一该用 ${} 的场景（动态表名、排序列名） |
| **插件注册顺序** | 分页 → 乐观锁 → 其他，顺序不能错 | `MybatisPlusConfig.java` | 能解释为什么分页插件必须最先注册 |

### 4. 统一响应 + 异常处理

| 学什么 | 怎么理解 | 对应代码 | 怎么验证掌握 |
|--------|----------|----------|--------------|
| **Result<T> 统一响应体** | 前后端约定：code=200 成功，code!=200 失败，data 放业务数据 | `Result.java` | 能解释为什么不用 HTTP 状态码表达业务错误 |
| **ErrorCode 枚举管理错误码** | 200/400/401/403/500 + 1000+ 业务自定义 | `ErrorCode.java` | 能说出错误码分段的设计原则 |
| **BusinessException 业务异常** | 携带 code 字段的可预期异常，与系统异常区分 | `BusinessException.java` | 能说出两种构造器的使用场景 |
| **@RestControllerAdvice 全局异常** | 拦截所有异常，分级处理 | `GlobalExceptionHandler.java` | 能画出异常处理链：BusinessException → 校验异常 → 403 → 401 → 500 |
| **业务异常为什么返回 HTTP 200** | 业务异常是可预期的，不是系统错误；前端统一看 code 字段 | `GlobalExceptionHandler.java` | 能在面试中回答这个高频追问 |

### 5. Spring Security 最小配置

| 学什么 | 怎么理解 | 对应代码 | 怎么验证掌握 |
|--------|----------|----------|--------------|
| **SecurityFilterChain Bean** | Spring Security 6 不再继承 WebSecurityConfigurerAdapter | `SecurityConfig.java` | 能写出 SecurityFilterChain 的基本配置代码 |
| **CSRF 为什么禁用** | CSRF 基于 Session+Cookie，JWT 在 Header 中不受影响 | `SecurityConfig.java` | 能解释什么场景该开 CSRF、什么场景该关 |
| **STATELESS 模式** | 不创建 Session，每个请求必须自带 Token | `SecurityConfig.java` | 能对比 Session 模式和 JWT 模式的区别 |
| **BCrypt 密码加密** | 自动加盐，每次编码结果不同，抗彩虹表 | `SecurityConfig.java` | 能解释 BCrypt 和 MD5+Salt 的安全性差异 |

### 6. 测试方法

| 学什么 | 怎么理解 | 对应代码 | 怎么验证掌握 |
|--------|----------|----------|------------|
| **集成测试 vs 单元测试** | 集成测试需要 Spring 容器，单元测试不需要 | 两个测试文件 | 能说出两类测试的区别和各自适用场景 |
| **@Transactional 回滚** | 测试后自动回滚，保证种子数据干净 | `RbacInfrastructureIntegrationTest.java` | 能解释如果不用 @Transactional 会出现什么问题 |
| **@Nested 分组测试** | JUnit 5 内嵌类，逻辑分组 | `RbacInfrastructureIntegrationTest.java` | 能说明 SeedDataTests / CrudTests / AssociationTests 各验证什么 |

### 7. JWT 认证体系（模块三）

| 学什么 | 怎么理解 | 对应代码 | 怎么验证掌握 |
|--------|----------|----------|------------|
| **JWT 结构（Header.Payload.Signature）** | Base64 编码的 Header + Payload + HMAC 签名，Payload 不是加密 | `JwtUtils.java` | 能用 jwt.io 解码一个 Token 并说出每段的作用 |
| **双 Token 机制** | Access Token 短期 JWT（15min）+ Refresh Token 长期 UUID（7d）+ 存 Redis | `JwtUtils.java` + `AuthService.java` | 能解释为什么 Refresh Token 不做成 JWT |
| **JwtUtils 生成/解析/验证** | Jwts.builder() 签发、parseSignedClaims() 解析、try-catch 验证 | `JwtUtils.java` | 能说出 Claims 中 sub/username/roles/type 各字段的含义 |
| **OncePerRequestFilter** | 保证每个请求只执行一次，GenericFilterBean 可能被 forward 重复调用 | `JwtAuthenticationFilter.java` | 能说出和 GenericFilterBean 的区别 |
| **SecurityContext 注入** | 解析 Token 后构建 UsernamePasswordAuthenticationToken 放入 SecurityContextHolder | `JwtAuthenticationFilter.java` | 能说出三参数构造器（已认证）vs 两参数（未认证）的区别 |
| **AuthenticationEntryPoint** | Filter 层 401 异常处理，@RestControllerAdvice 管不到 Filter 层 | `JwtAuthenticationEntryPoint.java` | 能画出 Filter 层异常 vs Controller 层异常的处理链路 |
| **AccessDeniedHandler** | Filter 层 403 异常处理，已认证但无权限时触发 | `JwtAccessDeniedHandler.java` | 能区分 401（未认证）和 403（已认证无权限）的触发场景 |
| **防用户名枚举攻击** | 用户不存在和密码错误返回同一个错误码（INVALID_CREDENTIALS） | `AuthService.java` 第 72 行 | 能解释为什么不能分别提示"用户不存在"和"密码错误" |
| **Refresh Token 存储与刷新** | 生产环境存 Redis，开发环境用 ConcurrentHashMap；刷新时双 Token 都更新 | `AuthService.java` | 能解释 Redis 双向索引（正向+反向查找）为什么比遍历 Map 好 |
| **JWT 密钥管理** | `${JWT_SECRET:默认值}`，生产环境通过环境变量注入，密钥 ≥ 32 字节 | `application.yml` + `JwtUtils.java` | 能解释 HS256 vs RS256 的选择场景 |
| **@Valid 参数校验** | @NotBlank + @Valid 触发 JSR 380 校验，失败抛 MethodArgumentNotValidException | `LoginRequest.java` + `AuthController.java` | 能说出校验失败后的异常处理链路 |
| **DTO 与 Entity 分离** | DTO 是 API 层的数据传输对象，Entity 是数据库映射，分离后数据库字段变化不影响 API | `dto/` 目录下 3 个类 | 能解释为什么要分离 |

### 8. 动态 RBAC 权限控制（模块四）

| 学什么 | 怎么理解 | 对应代码 | 怎么验证掌握 |
|--------|----------|----------|------------|
| **AuthorizationManager 接口** | Spring Security 6 新接口，替代旧的 FilterSecurityInterceptor，实现 check() 返回 AuthorizationDecision | `DynamicAuthorizationManager.java` | 能说出 check() 方法的参数和返回值含义 |
| **动态鉴权 vs 静态鉴权** | 动态从 DB 读取 URL→权限映射，修改数据库即可生效；静态在 SecurityConfig 硬编码 | `SecurityConfig.java` + `DynamicAuthorizationManager.java` | 能对比两种方式的优劣和适用场景 |
| **URL→权限映射缓存** | PermissionCacheService 从 DB 加载 "METHOD:URL" → [permCodes] 映射，懒加载 + 双重检查锁 | `PermissionCacheService.java` | 能解释为什么要缓存、懒加载和双重检查锁的原理 |
| **用户权限缓存** | UserPermissionService 查询用户权限编码集合，ConcurrentHashMap 替代 Redis | `UserPermissionService.java` | 能说出 computeIfAbsent 的缓存策略 |
| **通配符匹配** | `*` 匹配一层路径、`**` 匹配多层路径，优先精确匹配 | `DynamicAuthorizationManager.matchPattern()` | 能写出 /api/v1/users/* 匹配 /api/v1/users/1 的逻辑 |
| **权限热更新** | 修改 DB 后调用 refreshCache() + clearUserPermCache()，无需重启 | 两个 Service 的刷新方法 | 能解释为什么不用 @RefreshScope |
| **Cache Aside Pattern** | 先改 DB 再清缓存，不用 TTL 被动过期 | 两个 Service 的缓存策略 | 能解释为什么不能先清缓存再改 DB |
| **UserController 不需要 @PreAuthorize** | DynamicAuthorizationManager 在 Filter 层自动判断，Controller 不需要权限注解 | `UserController.java` | 能对比 @PreAuthorize 和 DynamicAuthorizationManager 的判断时机 |
### 9. API 接口实现（模块五）

| 学什么 | 怎么理解 | 对应代码 | 怎么验证掌握 |
|--------|----------|----------|--------------|
| **RESTful API 设计** | URL 含名词不含动词，HTTP 方法语义，嵌套资源 `/users/{id}/roles`，版本号 `/v1/` | `UserController.java` + `RoleController.java` | 能说出 PUT vs PATCH 的区别，能设计一个角色管理的 URL 方案 |
| **DTO 分层（Entity/VO/Request）** | Entity 映射 DB；Request 是前端传入含校验注解；VO 是返回前端的安全数据不含密码 | `dto/` 目录下全部类 | 能说出三者分离的两个原因（安全 + 解耦） |
| **@Valid 参数校验** | @NotBlank/@Size/@Email/@Pattern + @Valid 触发 JSR 380 校验，失败 HTTP 400 | `UserCreateRequest.java` + `GlobalExceptionHandler.java` | 能说出校验失败后的完整异常处理链路 |
| **PageResult<T> 分页包装器** | 屏蔽 IPage 的 MP 内部细节，API 合同和框架解耦 | `common/PageResult.java` + `UserService.java` | 能解释为什么不直接返回 IPage<T> |
| **MyBatis-Plus selectPage()** | `new Page<>(page, size)` → `selectPage()` 自动注入 LIMIT/OFFSET | `UserService.listUsers()` | 能说出深分页问题和游标分页优化方案 |
| **@Transactional readOnly=true** | 提示 DB 走读副本，Hibernate 不追踪实体状态变更 | `UserService.java` 读方法 | 能说出哪些操作需要 readOnly=true |
| **先删后插（分配操作标准模式）** | 先删该实体的所有关联，再批量插入新关联，比 diff 更新简单 | `UserService.assignRoles()` + `RoleService.assignPermissions()` | 能解释为什么用先删后插而不是 diff |
| **自定义注解（@OperationLog）** | @Target/@Retention/@Documented 三个元注解，RUNTIME 保留才能被 AOP 反射读取 | `aspect/OperationLog.java` | 能写出一个自定义注解的完整代码 |
| **@Around AOP 切面** | @Around 包裹方法，pjp.proceed() 执行被拦截方法，finally 保证日志一定记录 | `OperationLogAspect.java` | 能说出 @Around 与 @After/@Before 的区别 |
| **日志不影响主流程** | saveLog() 内 try-catch，日志存储失败不抛异常给主流程 | `OperationLogAspect.saveLog()` | 能解释这个 try-catch 为什么必须在里面而不是外面 |
| **为什么不用 @PreAuthorize** | JWT 只存了 ROLE_ADMIN（角色），不存 user:list（权限码），hasAuthority 匹配不到 | `SecurityConfig.java` + `DynamicAuthorizationManager.java` | 能说出 hasAuthority vs hasRole 的区别，以及本项目为什么都不用 |


---

## 二、面试高频但代码中尚未直接体现的知识点

这些知识点面试常问，但当前代码没有直接落地。你需要通过面试文档背下来。

| 学什么 | 面试怎么问 | 对应面试文档 | 掌握标准 |
|--------|-----------|--------------|----------|
| **IOC 三级缓存** | Spring 如何解决循环依赖？ | `java-spring-01-ioc.md` | 能说出 singletonObjects / earlySingletonObjects / singletonFactories 三个容器的作用 |
| **Bean 生命周期** | @PostConstruct 和 InitializingBean 谁先执行？ | `java-spring-01-ioc.md` | 能按顺序背出：实例化 → 属性填充 → Aware → BPP Before → @PostConstruct → afterPropertiesSet → BPP After → 使用 → 销毁 |
| **AOP JDK/CGLIB 选择** | Spring 怎么决定用 JDK 还是 CGLIB 代理？ | `java-spring-02-aop.md` | 能说出有接口用 JDK、无接口用 CGLIB；Boot 默认 CGLIB |
| **@Transactional 同类调用失效** | 为什么内部调用 this.method() 事务不生效？ | `java-spring-02-aop.md` | 能解释不走代理 → 事务拦截器不执行；能说出 3 种解决方案 |
| **Spring Boot 自动配置原理** | @SpringBootApplication 做了什么？Starter 怎么生效？ | `java-spring-03-boot-autoconfig.md` | 能说出 @ConditionalOnClass / @ConditionalOnMissingBean 的判断逻辑 |
| **Token 黑名单机制** | 退出登录后如何让 JWT 立即失效？ | `java-spring-05-security-jwt.md` | 能说出将 Token jti 存 Redis 黑名单 + Filter 检查的方案 |
| **SecurityContext 异步传递** | @Async 方法中能获取当前登录用户吗？ | `java-spring-05-security-jwt.md` | 能说出 MODE_INHERITABLETHREADLOCAL 或 TaskDecorator 两种方案 |

---

## 三、后续模块要学的内容（还没写代码）

### 模块三：JWT 认证体系（✅ 已完成）

详见 [module3-learning.md](./module3-learning.md)。

| 已学什么 | 核心概念 | 对应面试 |
|----------|----------|----------|
| **JwtUtils** | JWT 生成/解析/验证，HS256 签名，密钥管理 | 面试题 2（JWT vs Session） |
| **JwtAuthenticationFilter** | OncePerRequestFilter 拦截请求，从 Header 取 Token，注入 SecurityContext | 面试题 1（认证流程） |
| **Access Token + Refresh Token 双 Token** | Access 15min JWT + Refresh 7d UUID + 存 Redis | 面试题 2 追问 |
| **AuthService** | 登录 5 步流程 + 刷新 + 退出 + 防用户名枚举 | 完整认证链路 |
| **AuthenticationEntryPoint + AccessDeniedHandler** | Filter 层 401/403 异常返回 JSON | 面试题追问 |
| **AuthController** | RESTful API 设计 + @Valid 校验 + SecurityContext 获取用户 | MVC 接口规范 |

### 模块四：动态 RBAC 权限控制（✅ 已完成）

详见 [module4-learning.md](./module4-learning.md)。

| 已学什么 | 核心概念 | 对应面试 |
|----------|----------|----------|
| **PermissionCacheService** | URL→权限映射缓存，懒加载 + 双重检查锁 | 面试题 5（动态权限） |
| **UserPermissionService** | 用户权限查询 + 缓存，computeIfAbsent | 面试题 5 追问（缓存策略） |
| **DynamicAuthorizationManager** | AuthorizationManager 实现，通配符匹配 + 动态鉴权 | 面试题 5（动态权限控制） |
| **权限热更新** | 修改 DB + 刷新缓存，无需重启 | 企业实践 |
| **UserController** | 无需 @PreAuthorize，动态鉴权自动判断 | 面试题 3 追问 |

### 模块五：API 接口实现（✅ 已完成）

详见 [module5-learning.md](./module5-learning.md)。

| 已学什么 | 核心概念 | 对应面试 |
|----------|----------|----------|
| **UserController + RoleController** | RESTful API 设计，URL 规范，嵌套资源 | 面试题 4（RESTful 设计规范） |
| **DTO 分层** | Entity/VO/Request 三层分离，屏蔽密码字段，解耦 DB 和 API | 面试题 4（参数校验+DTO） |
| **PageResult<T>** | 通用分页包装器，屏蔽 IPage 细节 | 面试题 6（分页接口如何设计） |
| **Bean Validation** | @Valid + @NotBlank/@Size/@Email，失败 HTTP 400 | 面试题 4（参数校验） |
| **Service 事务设计** | readOnly=true（读）/ rollbackFor=Exception.class（写） | 面试题 7（@Transactional 失效场景） |
| **先删后插** | 权限分配标准实现，比 diff 更新简单且正确 | 企业实践 |
| **@OperationLog 自定义注解** | @Target/@Retention/@Documented，RUNTIME 保留，AOP 反射读取 | 面试题 4（AOP 注解） |
| **OperationLogAspect @Around** | pjp.proceed()、finally 保证记录、saveLog() try-catch 不影响主流程 | 面试题 4（AOP 通知类型） |

### 模块六：测试与优化

| 要学什么 | 核心概念 | 对应面试 |
|----------|----------|----------|
| **MockMvc** | 模拟 HTTP 请求测试 Controller | 测试方法 |
| **@WithMockUser** | 模拟认证用户测试权限 | 测试方法 |

---

## 四、自检清单

读完代码后，逐项勾选。**全部能打勾 = 模块一 & 二 & 三的学习目标完成。**

- [ ] 能说出 `@SpringBootApplication` 包含哪三个注解，各自干什么
- [ ] 能画出 RBAC 5 张表的 ER 图，解释每张表的作用
- [ ] 能解释 `LambdaQueryWrapper` 比 `QueryWrapper` 好在哪
- [ ] 能说出 `@TableLogic` 改写 SQL 的时机（SQL 构建期，不是 AOP）
- [ ] 能写出逻辑删除后 `deleteById` 实际执行的 SQL
- [ ] 能解释乐观锁并发冲突时 `updateById` 为什么返回 false
- [ ] 能说出 `strictInsertFill` 和 `setFieldValByName` 的区别
- [ ] 能画出 GlobalExceptionHandler 的异常处理链（5 种异常 → 5 种处理）
- [ ] 能解释业务异常为什么返回 HTTP 200
- [ ] 能说出 CSRF 禁用的前提条件（JWT 在 Header 中，不在 Cookie 中）
- [ ] 能对比 BCrypt 和 MD5+Salt 的安全性差异
- [ ] 能说出 `#{}` 和 `${}` 的区别及各自适用场景
- [ ] 能解释 MP 插件注册顺序为什么不能错
- [ ] 能说出集成测试和单元测试的区别
- [ ] 能解释 `@Transactional` 在测试中的作用
- [ ] 能用 jwt.io 解码 Access Token 并说出 Header/Payload/Signature 各段内容
- [ ] 能解释为什么 Refresh Token 不做成 JWT
- [ ] 能画出 JwtAuthenticationFilter 的 Token 解析流程（5 步）
- [ ] 能说出 OncePerRequestFilter 和 GenericFilterBean 的区别
- [ ] 能解释 AuthenticationEntryPoint 和 @RestControllerAdvice 各自管哪层的异常
- [ ] 能说出 401（未认证）和 403（已认证无权限）的触发场景
- [ ] 能解释防用户名枚举攻击为什么重要
- [ ] 能说出退出登录后 Access Token 为什么还能用及解决方案
- [ ] 能对比 HS256 和 RS256 的适用场景
- [ ] 能解释动态鉴权 vs 静态鉴权的区别和适用场景
- [ ] 能说出 AuthorizationManager.check() 的参数和返回值含义
- [ ] 能解释 URL→权限缓存为什么要懒加载 + 双重检查锁
- [ ] 能写出通配符匹配逻辑：* 匹配一层、** 匹配多层
- [ ] 能解释权限热更新的完整流程（修改 DB → 刷新缓存 → 立即生效）
- [ ] 能解释 Cache Aside Pattern 为什么先改 DB 再清缓存
- [ ] 能对比 @PreAuthorize 和 DynamicAuthorizationManager 的判断时机
- [ ] 能说出 RESTful API 的 URL 设计规则（名词+HTTP 方法，嵌套资源，版本号）
- [ ] 能解释 Entity / VO / Request 三者的职责分工和分离的原因
- [ ] 能说出 @Valid 校验失败后的异常处理链路（MethodArgumentNotValidException → HTTP 400）
- [ ] 能解释 PageResult<T> 为什么不直接返回 IPage<T>
- [ ] 能说出深分页问题和游标分页优化的思路
- [ ] 能说出先删后插为什么比 diff 更新简单
- [ ] 能写出 @OperationLog 自定义注解的完整代码（含三个元注解）
- [ ] 能说出 @Around 比 @After 多了什么能力（包裹方法、计算耗时、修改返回值）
- [ ] 能解释 saveLog() 内 try-catch 的作用（日志不能影响主流程）
- [ ] 能解释本项目为什么不用 @PreAuthorize（JWT 只含 role，不含 permission code）

---

## 五、推荐学习顺序

```
第 1 轮：理解"做了什么"
  1. 读 schema.sql → 理解 5 张表
  2. 读 BaseEntity.java → 理解审计 + 乐观锁 + 逻辑删除
  3. 读 5 个 Mapper → 理解 BaseMapper 零 SQL CRUD
  4. 读 JwtUtils.java → 理解 Token 生成/解析/验证
  5. 读 JwtAuthenticationFilter.java → 理解请求认证链路
  6. 读 DynamicAuthorizationManager.java → 理解动态鉴权
  7. 跑 mvn test → 看测试通过，建立信心

第 2 轮：理解"为什么这么做"
  1. 读 code-reading-guide.md → 知识点↔代码映射
  2. 读 module1-2-learning.md → 模块一二核心原理
  3. 读 module3-learning.md → 模块三核心原理（双 Token、Filter 异常处理等）
  4. 读 module4-learning.md → 模块四核心原理（动态鉴权、权限缓存、通配符匹配）
  5. 读面试文档 → 对照代码理解面试题

第 3 轮：验证掌握
  1. 对着自检清单逐项确认
  2. 做练习（module1-2-learning.md + module3-learning.md 末尾的练习）
  3. 准备进入模块六（测试与优化）
```