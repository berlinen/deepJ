# RBAC 项目代码阅读指南 + Spring 学习内容总结

> 本文档把 RBAC 项目已有代码和面试知识串联起来，帮你明确"要学什么"和"代码对应哪个知识点"。
> 所有文件路径均相对于项目根目录 `projects/rbac-system/`。

---

## 一、代码结构总览

```
src/main/java/com/deepjava/rbacsystem/
├── RbacSystemApplication.java    ← @SpringBootApplication 入口
├── config/                       ← Spring 配置（IOC + Boot 自动配置）
│   ├── SecurityConfig.java       ← Spring Security 完整配置（JWT + 异常处理）
│   ├── MybatisPlusConfig.java    ← MP 插件链注册
│   └── AuditingMetaObjectHandler.java ← 审计字段自动填充
├── security/                     ← 安全层（模块三 & 四）
│   ├── JwtUtils.java             ← JWT 生成/解析/验证工具类
│   ├── JwtAuthenticationFilter.java ← OncePerRequestFilter，解析 Token
│   ├── JwtAuthenticationEntryPoint.java ← Filter 层 401 异常处理
│   ├── JwtAccessDeniedHandler.java    ← Filter 层 403 异常处理
│   └── DynamicAuthorizationManager.java ← 动态 RBAC 鉴权（模块四）
├── aspect/                       ← AOP 切面（模块五）
│   ├── OperationLog.java         ← 自定义操作日志注解
│   └── OperationLogAspect.java   ← @Around 操作日志切面
├── controller/                   ← REST API
│   ├── AuthController.java       ← 登录/刷新/退出
│   ├── UserController.java       ← 用户管理（完整 CRUD + 分配角色）
│   └── RoleController.java       ← 角色管理（完整 CRUD + 分配权限）
├── service/                      ← 业务层
│   ├── AuthService.java          ← 登录/刷新/退出业务逻辑
│   ├── UserService.java          ← 用户业务逻辑（模块五）
│   ├── RoleService.java          ← 角色业务逻辑（模块五）
│   ├── PermissionCacheService.java ← URL→权限映射缓存（模块四）
│   └── UserPermissionService.java ← 用户权限查询+缓存（模块四）
├── dto/                          ← 数据传输对象
│   ├── LoginRequest.java         ← 登录请求 DTO
│   ├── LoginResponse.java        ← 登录响应 DTO（双 Token）
│   ├── RefreshRequest.java       ← 刷新 Token 请求 DTO
│   ├── UserVO.java               ← 用户视图对象（不含密码）
│   ├── UserCreateRequest.java    ← 创建用户请求（含 @Valid 注解）
│   ├── UserUpdateRequest.java    ← 更新用户请求（字段可选）
│   ├── PageQuery.java            ← 分页查询参数
│   ├── RoleVO.java               ← 角色视图对象
│   └── RoleCreateRequest.java    ← 创建角色请求
├── entity/                       ← 数据实体（MyBatis-Plus）
│   ├── BaseEntity.java           ← 审计 + 乐观锁 + 逻辑删除基类
│   ├── SysUser.java              ← 用户实体
│   ├── SysRole.java              ← 角色实体
│   ├── SysPermission.java        ← 权限实体
│   ├── SysUserRole.java          ← 用户-角色关联
│   ├── SysRolePermission.java    ← 角色-权限关联
│   └── SysOperationLog.java      ← 操作日志实体（不可变审计日志）
├── mapper/                       ← 数据访问层（MyBatis-Plus）
│   ├── UserMapper.java           ← BaseMapper + @Select 多表联查
│   ├── RoleMapper.java           ← BaseMapper + selectPermCodesByRoleId
│   ├── PermissionMapper.java     ← BaseMapper 单表 CRUD
│   ├── UserRoleMapper.java       ← BaseMapper 单表 CRUD
│   ├── RolePermissionMapper.java ← BaseMapper 单表 CRUD
│   └── OperationLogMapper.java   ← 操作日志写入
└── common/                       ← 统一基础设施（MVC 接口规范）
    ├── Result.java               ← 统一响应体
    ├── ErrorCode.java            ← 错误码枚举
    ├── BusinessException.java    ← 业务异常
    ├── PageResult.java           ← 通用分页响应包装器（模块五）
    └── GlobalExceptionHandler.java ← 全局异常处理

src/test/java/com/deepjava/rbacsystem/
├── RbacInfrastructureIntegrationTest.java ← 集成测试（14 项）
├── security/JwtUtilsTest.java             ← JwtUtils 单元测试（11 项）
├── security/DynamicAuthorizationTest.java  ← 动态鉴权集成测试（16 项）
├── controller/AuthControllerTest.java     ← AuthController 集成测试（8 项）
├── controller/UserControllerTest.java     ← 用户 API 集成测试（12 项，模块五）
├── controller/RoleControllerTest.java     ← 角色 API 集成测试（11 项，模块五）
└── common/ResultTest.java                 ← Result 单元测试（6 项）

src/main/resources/
├── application.yml               ← 全局配置 + JWT 配置
├── application-dev.yml           ← H2 开发环境
└── db/
    ├── schema.sql                ← 5 张表 DDL + 索引
    └── data.sql                  ← 种子数据
```

---

## 二、知识点 ↔ 代码文件映射表

| 要学的知识点 | 面试文档 | RBAC 代码文件 | 关键概念 |
|---|---|---|---|
| IOC / DI | `../../docs/interview/spring/java-spring-01-ioc.md` | `SecurityConfig` @Bean、`@Autowired` 注入 | 容器管理 Bean 生命周期、依赖注入 |
| AOP | `../../docs/interview/spring/java-spring-02-aop.md` | `GlobalExceptionHandler` (@RestControllerAdvice)、`OperationLogAspect` (@Around) | 代理模式、切面、通知类型、自定义注解 |
| Boot 自动配置 | `../../docs/interview/spring/java-spring-03-boot-autoconfig.md` | `RbacSystemApplication` @SpringBootApplication、MP Starter | 条件装配、Starter 机制 |
| MVC 接口规范 | `../../docs/interview/spring/java-spring-04-mvc-api.md` | `Result<T>`、`ErrorCode`、`GlobalExceptionHandler`、`UserController`、`RoleController`、`UserCreateRequest`、`PageResult<T>` | 统一响应、全局异常、参数校验、RESTful 设计、DTO 分层、分页 |
| Security + JWT | `../../docs/interview/spring/java-spring-05-security-jwt.md` | `SecurityConfig` + `JwtUtils` + `JwtAuthenticationFilter` + `JwtAuthenticationEntryPoint` + `JwtAccessDeniedHandler` + `AuthService` | 认证链路、双 Token、Filter 异常处理、CSRF、STATELESS |
| MyBatis-Plus | `../../docs/interview/spring/java-spring-06-mybatis-plus.md` | `BaseEntity`、Mapper、`MybatisPlusConfig`、`AuditingMetaObjectHandler` | BaseMapper、逻辑删除、乐观锁、自动填充 |

---

## 三、按文件的学习要点速查

### security/ — JWT 认证核心（模块三新增）

#### JwtUtils.java（学 JWT 生成/解析/验证）
- **学什么**：JWT 结构、双 Token 机制、HS256 签名、密钥管理
- **面试对应**：面试题 2（JWT vs Session）、面试题 2 追问（双 Token）
- **代码看点**：
  1. `generateAccessToken()` — Jwts.builder() 签发，sub=userId, claim(username/roles/type)
  2. `generateRefreshToken()` — UUID 代替 JWT，可控失效
  3. `parseToken()` — Jwts.parser().verifyWith().build().parseSignedClaims()
  4. `validateToken()` — try-catch 包装，返回 boolean
  5. `getSigningKey()` — Keys.hmacShaKeyFor()，密钥 ≥ 32 字节
  6. `${JWT_SECRET:默认值}` — 生产环境通过环境变量注入

#### JwtAuthenticationFilter.java（学 OncePerRequestFilter + SecurityContext）
- **学什么**：OncePerRequestFilter、Token 解析流程、SecurityContext 注入
- **面试对应**：面试题 1（认证流程）、SecurityContext 线程安全
- **代码看点**：
  1. `doFilterInternal()` — resolveToken → validateToken → parseToken → 构建 Authentication → setAuthentication
  2. `resolveToken()` — 从 Authorization Header 取 "Bearer xxxxx"
  3. `UsernamePasswordAuthenticationToken(userId, null, authorities)` — 三参数构造器 = 已认证
  4. 为什么不查数据库？→ JWT 自包含，减少 DB 压力

#### JwtAuthenticationEntryPoint.java（学 Filter 层 401 异常处理）
- **学什么**：AuthenticationEntryPoint 接口、为什么 @RestControllerAdvice 管不到 Filter 层
- **面试对应**：面试题追问（Filter 层 vs Controller 层异常处理）
- **代码看点**：
  1. `commence()` — 设置 HTTP 401 + 返回 JSON Result
  2. 前后端分离项目不重定向登录页，返回 JSON 让前端决定行为

#### JwtAccessDeniedHandler.java（学 Filter 层 403 异常处理）
- **学什么**：AccessDeniedHandler 接口、401 vs 403 的触发场景
- **面试对应**：面试题追问（权限不足的处理）
- **代码看点**：
  1. `handle()` — 设置 HTTP 403 + 返回 JSON Result
  2. 401 = 未认证（没 Token），403 = 已认证但无权限

### service/ — 业务层（模块三新增）

#### AuthService.java（学登录/刷新/退出业务逻辑）
- **学什么**：登录 5 步流程、防用户名枚举攻击、Refresh Token 存储、JWT 密钥管理
- **面试对应**：面试题 1（认证流程）、面试题 2 追问（双 Token 刷新）
- **代码看点**：
  1. `login()` — 查用户 → 验密码 → 检查状态 → 查权限 → 生成双 Token
  2. 防用户名枚举：`user == null || !matches()` 统一返回 INVALID_CREDENTIALS
  3. `refreshTokenStore` — ConcurrentHashMap 替代 Redis（开发环境）
  4. `refresh()` — 遍历 Map 找 userId，生产环境用 Redis 双向索引 O(1)
  5. `logout()` — 删除 Refresh Token，Access Token 过期前仍有效

### controller/ — REST API（模块三新增）

#### AuthController.java（学认证 REST API）
- **学什么**：RESTful API 设计、@Valid 校验、SecurityContext 获取用户
- **面试对应**：面试题 3（@PreAuthorize vs @Secured）前置知识
- **代码看点**：
  1. `POST /api/v1/auth/login` — @Valid @RequestBody 触发 JSR 380 校验
  2. `POST /api/v1/auth/refresh` — 用 Refresh Token 换新 Token
  3. `POST /api/v1/auth/logout` — 从 SecurityContext 获取 userId
  4. `auth.getPrincipal() instanceof Long userId` — Java 21 模式匹配

### dto/ — 数据传输对象（模块三新增）

#### LoginRequest / LoginResponse / RefreshRequest（学 DTO 设计）
- **学什么**：DTO 与 Entity 分离、@NotBlank 校验、双 Token 响应设计
- **代码看点**：
  1. LoginRequest — @NotBlank + @Valid 校验用户名密码
  2. LoginResponse — accessToken + refreshToken + tokenType + expiresIn
  3. RefreshRequest — 只需 refreshToken 字段
  4. DTO ≠ Entity：API 层数据传输 vs 数据库映射，分离后互不影响

### config/ — Spring 配置层

#### SecurityConfig.java（学 Security + JWT 完整配置）
- **学什么**：SecurityFilterChain Bean 配置、JwtFilter 注册、异常处理、CSRF 禁用、STATELESS
- **面试对应**：面试题 1（认证流程）、2（JWT vs Session）、4（CSRF）
- **代码看点**：
  1. `http.csrf(csrf -> csrf.disable())` — 为什么禁用？因为 JWT 不依赖 Cookie
  2. `sessionManagement.sessionCreationPolicy(STATELESS)` — 不创建 Session
  3. `authorizeHttpRequests` — /api/v1/auth/** permitAll，其他 authenticated
  4. `exceptionHandling` — EntryPoint(401) + AccessDeniedHandler(403)
  5. `addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)` — JWT Filter 位置
  6. `passwordEncoder()` Bean — BCrypt 自动加盐

#### MybatisPlusConfig.java（学 MyBatis-Plus 插件）
- **学什么**：MybatisPlusInterceptor 机制、插件注册顺序、@MapperScan
- **面试对应**：面试题 5（乐观锁）+ 分页原理
- **代码看点**：
  1. 插件链注册顺序：分页 → 乐观锁（顺序不能错）
  2. DbType.H2 开发环境，生产切 MYSQL
  3. @MapperScan 扫描 Mapper 包

#### AuditingMetaObjectHandler.java（学 MP 自动填充）
- **学什么**：MetaObjectHandler 回调、strict 模式、SecurityContext 取操作人
- **面试对应**：面试题 6（自动填充原理）
- **代码看点**：
  1. insertFill vs updateFill 的填充字段差异
  2. strictInsertFill 只填充 null，不覆盖已有值
  3. 从 SecurityContextHolder 获取当前登录人，未登录回退 "system"

### entity/ — 数据实体层

#### BaseEntity.java（学逻辑删除 + 乐观锁）
- **学什么**：@TableField(fill) 审计填充、@Version 乐观锁、@TableLogic 逻辑删除
- **面试对应**：面试题 4（逻辑删除）、5（乐观锁）、6（自动填充）
- **代码看点**：
  1. FieldFill.INSERT vs INSERT_UPDATE 区别
  2. @Version 每次更新自动 +1，WHERE 条件带旧版本
  3. @TableLogic 让 deleteById 变成 UPDATE is_deleted=1

#### SysUser / SysRole / SysPermission（学实体设计）
- **学什么**：@TableName 表映射、@TableId 自增主键、@EqualsAndHashCode(callSuper)
- **代码看点**：
  1. SysRole 的 roleCode 用 ROLE_ 前缀（兼容 Spring Security）
  2. SysPermission 的 permCode 用 "资源:操作" 格式（如 user:list）
  3. SysPermission 的 resourceUrl + method 映射到 API 端点

#### SysUserRole / SysRolePermission（学关联表设计）
- **学什么**：纯关联表不继承 BaseEntity、唯一索引防重复分配
- **代码看点**：
  1. 不需要审计字段和逻辑删除（关系撤销即删除行）
  2. 两参构造器方便批量分配

### mapper/ — 数据访问层

#### UserMapper.java（学多表关联查询）
- **学什么**：BaseMapper 继承 + @Select 自定义 SQL、RBAC 链路查询
- **面试对应**：面试题 1（MyBatis vs MP）、2（#{} vs ${}）
- **代码看点**：
  1. selectRoleCodesByUserId — 用户 → 角色联查（3 表）
  2. selectPermCodesByUserId — 用户 → 权限联查（4 表）
  3. Text Block """...""" 是 Java 15+ 多行字符串语法
  4. #{userId} 是预编译参数，安全无注入风险

#### 其他 4 个 Mapper（学 BaseMapper 通用 CRUD）
- **学什么**：继承 BaseMapper 获得零 SQL CRUD、@Mapper vs @MapperScan
- **代码看点**：每个 Mapper 只需继承 BaseMapper + 标注实体类型，就自动有 insert/delete/update/select

### common/ — 统一基础设施

#### Result.java（学统一响应体）
- **学什么**：泛型设计 Result<T>、静态工厂方法、前后端约定
- **面试对应**：面试题 2（统一响应体）
- **代码看点**：
  1. ok(data) 成功、fail(code, msg) 失败 — 前端只看 code 字段
  2. timestamp 用 System.currentTimeMillis()

#### ErrorCode.java（学错误码设计）
- **学什么**：枚举管理错误码、HTTP 状态码 vs 业务错误码
- **面试对应**：面试题 3（全局异常处理）
- **代码看点**：200 成功、400-499 客户端错误、1000+ 业务自定义

#### BusinessException.java（学业务异常）
- **学什么**：可预期异常 vs 系统异常、携带 code 字段
- **代码看点**：两个构造器 — ErrorCode 枚举版 + 自定义 code/msg 版

#### GlobalExceptionHandler.java（学全局异常处理）
- **学什么**：@RestControllerAdvice + @ExceptionHandler、异常分级处理
- **面试对应**：面试题 3（全局异常处理）
- **代码看点**：
  1. BusinessException → HTTP 200 + code!=200（可预期）
  2. MethodArgumentNotValidException → HTTP 400（参数校验）
  3. AccessDeniedException → HTTP 403（权限不足）
  4. AuthenticationException → HTTP 401（未认证）
  5. Exception → HTTP 500（兜底，隐藏堆栈）

### 测试文件

#### RbacInfrastructureIntegrationTest.java（学集成测试）
- **学什么**：@SpringBootTest、@AutoConfigureMockMvc、@Transactional 回滚、@Nested 分组、@DisplayName
- **代码看点**：
  1. SeedDataTests — 验证种子数据
  2. CrudTests — BaseMapper 增删改查 + 分页
  3. AssociationTests — 多表关联查询核心
  4. @Transactional 保证测试间数据隔离
  5. @AutoConfigureMockMvc — 与其他集成测试共享 Spring 上下文，避免 H2 data.sql 主键冲突

#### JwtUtilsTest.java（学纯 Java 单元测试 + ReflectionTestUtils）
- **学什么**：ReflectionTestUtils.setField() 注入 @Value 字段、JwtUtils 全方法覆盖
- **代码看点**：
  1. 不启动 Spring 容器，直接 new JwtUtils() + 手动注入配置
  2. Token 生成/解析/验证/过期/篡改 的完整覆盖
  3. Refresh Token 格式验证（32 位十六进制）

#### AuthControllerTest.java（学 MockMvc 集成测试）
- **学什么**：MockMvc 模拟 HTTP 请求、验证 Filter 链 + Controller 协作、JSON 断言
- **代码看点**：
  1. 登录成功 → jsonPath("$.data.accessToken").isNotEmpty()
  2. 登录失败 → jsonPath("$.code").value(1005)（防枚举攻击验证）
  3. 不带 Token → status().isUnauthorized()（Filter 层 401）
  4. 带 Token → status().isOk()（Filter 链路验证）
  5. 刷新 Token → 先登录取 refreshToken，再调用 /refresh

#### ResultTest.java（学单元测试）
- **学什么**：纯 Java 类的单元测试、不需要 Spring 容器、断言写法
- **代码看点**：每个测试覆盖一个工厂方法或构造器

---

## 四、学习路线建议（基于当前进度）

当前已完成：模块一（项目初始化 + 数据库设计）、模块二（统一基础设施）、模块三（JWT 认证体系）、模块四（动态 RBAC 权限控制）、模块五（API 接口实现）。共 80 项测试全部通过。

### 下一步要学什么？

1. **模块六：测试与优化**（TARGET 第 19-21 天）
   - MockMvc + @WithMockUser 测试 Controller 权限
   - Testcontainers 启动真实 MySQL/Redis 集成测试
   - 接口压测（JMeter / wrk），分析性能瓶颈
   - 对应面试：测试方法、接口性能优化

2. **扩展优化方向**
   - 操作日志异步化（@Async + 线程池 or MQ）
   - 参数校验分组（@Validated(Create.class) / @Validated(Update.class)）
   - PermissionController 实现（权限 CRUD）
   - N+1 查询优化（批量 IN 查询）

### 阅读代码的正确顺序

```
第一步：读面试文档，建立概念框架
第二步：读 RBAC 代码，对照面试知识点
第三步：跑测试，动手验证
第四步：写新代码（先写测试，再写实现）
```

具体阅读顺序：
1. `../../docs/interview/spring/java-spring-06-mybatis-plus.md` → 读 `entity/BaseEntity.java` → 读 `config/MybatisPlusConfig.java` → 跑集成测试
2. `../../docs/interview/spring/java-spring-04-mvc-api.md` → 读 `common/Result.java` → 读 `common/GlobalExceptionHandler.java` → 跑单元测试
3. `../../docs/interview/spring/java-spring-05-security-jwt.md` → 读 `security/JwtUtils.java` → 读 `security/JwtAuthenticationFilter.java` → 读 `service/AuthService.java`
4. `../../docs/interview/spring/java-spring-01-ioc.md` → 读 `config/` 下所有 @Bean → 理解 IOC 如何管理这些组件

---

## 五、面试高频考点清单

| 考点 | 重要性 | 是否已在 RBAC 代码中落地 |
|---|---|---|
| IOC 三级缓存解决循环依赖 | ⭐⭐⭐ | 否（纯概念题，用面试文档背） |
| AOP JDK/CGLIB 代理选择 | ⭐⭐⭐ | 是（@RestControllerAdvice 底层是 AOP） |
| @Transactional 同类调用失效 | ⭐⭐⭐⭐ | 否（后续 Service 层写事务时验证） |
| JWT vs Session | ⭐⭐⭐⭐⭐ | 是（JwtUtils + SecurityConfig STATELESS） |
| 双 Token 机制 | ⭐⭐⭐⭐⭐ | 是（JwtUtils + AuthService） |
| OncePerRequestFilter | ⭐⭐⭐⭐ | 是（JwtAuthenticationFilter） |
| Filter 层异常处理 | ⭐⭐⭐⭐ | 是（AuthenticationEntryPoint + AccessDeniedHandler） |
| CSRF 为什么禁用 | ⭐⭐⭐ | 是（SecurityConfig csrf.disable） |
| 防用户名枚举攻击 | ⭐⭐⭐ | 是（AuthService 统一错误码） |
| 统一响应体设计 | ⭐⭐⭐ | 是（Result<T>） |
| 全局异常处理 | ⭐⭐⭐⭐ | 是（GlobalExceptionHandler） |
| MP 逻辑删除原理 | ⭐⭐⭐⭐⭐ | 是（BaseEntity @TableLogic） |
| MP 乐观锁原理 | ⭐⭐⭐⭐⭐ | 是（BaseEntity @Version） |
| MP 自动填充原理 | ⭐⭐⭐⭐ | 是（AuditingMetaObjectHandler） |
| #{} vs ${} SQL 注入 | ⭐⭐⭐⭐⭐ | 是（UserMapper @Select） |
| RBAC 权限模型设计 | ⭐⭐⭐⭐⭐ | 是（5 张表 + 关联查询） |
| RESTful API 设计规范 | ⭐⭐⭐⭐ | 是（UserController + RoleController 完整实现） |
| DTO 分层设计 | ⭐⭐⭐⭐ | 是（Entity/VO/Request 三层分离） |
| Bean Validation | ⭐⭐⭐⭐ | 是（UserCreateRequest + GlobalExceptionHandler HTTP 400） |
| 分页设计（PageResult vs IPage） | ⭐⭐⭐ | 是（PageResult<T> 屏蔽 IPage 细节） |
| @Transactional readOnly + rollbackFor | ⭐⭐⭐⭐⭐ | 是（UserService + RoleService 完整事务设计） |
| 先删后插（权限分配） | ⭐⭐⭐ | 是（UserService.assignRoles + RoleService.assignPermissions） |
| 自定义注解（@Target/@Retention） | ⭐⭐⭐⭐ | 是（@OperationLog 自定义注解） |
| @Around AOP 切面 | ⭐⭐⭐⭐⭐ | 是（OperationLogAspect 操作日志） |
| 日志不影响主流程（try-catch 位置） | ⭐⭐⭐ | 是（OperationLogAspect.saveLog() try-catch） |