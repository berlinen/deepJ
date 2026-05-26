# RBAC 项目代码阅读指南 + Spring 学习内容总结

> 本文档把 RBAC 项目已有代码和面试知识串联起来，帮你明确"要学什么"和"代码对应哪个知识点"。
> 所有文件路径均相对于项目根目录 `projects/rbac-system/`。

---

## 一、代码结构总览

```
src/main/java/com/deepjava/rbacsystem/
├── RbacSystemApplication.java    ← @SpringBootApplication 入口
├── config/                       ← Spring 配置（IOC + Boot 自动配置）
│   ├── SecurityConfig.java       ← Spring Security 最小配置
│   ├── MybatisPlusConfig.java    ← MP 插件链注册
│   └── AuditingMetaObjectHandler.java ← 审计字段自动填充
├── entity/                       ← 数据实体（MyBatis-Plus）
│   ├── BaseEntity.java           ← 审计 + 乐观锁 + 逻辑删除基类
│   ├── SysUser.java              ← 用户实体
│   ├── SysRole.java              ← 角色实体
│   ├── SysPermission.java        ← 权限实体
│   ├── SysUserRole.java          ← 用户-角色关联
│   └── SysRolePermission.java    ← 角色-权限关联
├── mapper/                       ← 数据访问层（MyBatis-Plus）
│   ├── UserMapper.java           ← BaseMapper + @Select 多表联查
│   ├── RoleMapper.java           ← BaseMapper 单表 CRUD
│   ├── PermissionMapper.java     ← BaseMapper 单表 CRUD
│   ├── UserRoleMapper.java       ← BaseMapper 单表 CRUD
│   └── RolePermissionMapper.java ← BaseMapper 单表 CRUD
└── common/                       ← 统一基础设施（MVC 接口规范）
    ├── Result.java               ← 统一响应体
    ├── ErrorCode.java            ← 错误码枚举
    ├── BusinessException.java    ← 业务异常
    └── GlobalExceptionHandler.java ← 全局异常处理

src/test/java/com/deepjava/rbacsystem/
├── RbacInfrastructureIntegrationTest.java ← 集成测试（20 项）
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
| AOP | `../../docs/interview/spring/java-spring-02-aop.md` | `GlobalExceptionHandler` (@RestControllerAdvice)、后续 `@PreAuthorize` | 代理模式、切面、通知类型 |
| Boot 自动配置 | `../../docs/interview/spring/java-spring-03-boot-autoconfig.md` | `RbacSystemApplication` @SpringBootApplication、MP Starter | 条件装配、Starter 机制 |
| MVC 接口规范 | `../../docs/interview/spring/java-spring-04-mvc-api.md` | `Result<T>`、`ErrorCode`、`GlobalExceptionHandler` | 统一响应、全局异常、参数校验 |
| Security + JWT | `../../docs/interview/spring/java-spring-05-security-jwt.md` | `SecurityConfig`（已有）、JwtFilter（后续） | 认证链路、CSRF、STATELESS |
| MyBatis-Plus | `../../docs/interview/spring/java-spring-06-mybatis-plus.md` | `BaseEntity`、Mapper、`MybatisPlusConfig`、`AuditingMetaObjectHandler` | BaseMapper、逻辑删除、乐观锁、自动填充 |

---

## 三、按文件的学习要点速查

### config/ — Spring 配置层

#### SecurityConfig.java（学 Security + JWT）
- **学什么**：SecurityFilterChain Bean 配置、CSRF 禁用原因、STATELESS 模式、BCryptPasswordEncoder
- **面试对应**：面试题 1（认证流程）、2（JWT vs Session）、4（CSRF）
- **代码看点**：
  1. `http.csrf(csrf -> csrf.disable())` — 为什么禁用？因为 JWT 不依赖 Cookie
  2. `sessionManagement.sessionCreationPolicy(STATELESS)` — 不创建 Session
  3. `authorizeHttpRequests` — permitAll vs authenticated 的区别
  4. `passwordEncoder()` Bean — BCrypt 自动加盐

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
- **学什么**：@SpringBootTest、@Transactional 回滚、@Nested 分组、@DisplayName
- **代码看点**：
  1. SeedDataTests — 验证种子数据
  2. CrudTests — BaseMapper 增删改查 + 分页
  3. AssociationTests — 多表关联查询核心
  4. @Transactional 保证测试间数据隔离

#### ResultTest.java（学单元测试）
- **学什么**：纯 Java 类的单元测试、不需要 Spring 容器、断言写法
- **代码看点**：每个测试覆盖一个工厂方法或构造器

---

## 四、学习路线建议（基于当前进度）

当前已完成：模块一（项目初始化 + 数据库设计）和模块二（统一基础设施）。

### 下一步要学什么？

1. **模块三：JWT 认证体系**（TARGET 第 6-10 天）
   - JwtUtils：JWT 生成/解析/验证
   - JwtAuthenticationFilter：OncePerRequestFilter 拦截请求
   - AuthService：登录/刷新 Token 服务
   - 对应面试：Security + JWT 全部面试题
   - 学习顺序：先看面试文档 `../../docs/interview/spring/java-spring-05-security-jwt.md` → 再写代码

2. **模块四：动态 RBAC 权限控制**（TARGET 第 11-14 天）
   - PermissionCacheService：Redis 缓存权限映射
   - DynamicAuthorizationManager：根据 URL+方法动态鉴权
   - 对应面试：面试题 5（动态权限控制）
   - 学习顺序：先理解 RBAC 链路 → 再看代码 → 最后实现

3. **模块五：API 接口实现**（TARGET 第 15-18 天）
   - Controller 层：RESTful API + @PreAuthorize 鉴权
   - OperationLogAspect：AOP 操作日志
   - DTO 层：Request/Response 对象 + @Valid 校验
   - 对应面试：MVC 接口规范全部面试题 + AOP 事务失效面试题

4. **模块六：测试与优化**（TARGET 第 19-21 天）
   - MockMvc 测试 Controller
   - @WithMockUser 模拟认证
   - 接口压测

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
3. `../../docs/interview/spring/java-spring-05-security-jwt.md` → 读 `config/SecurityConfig.java` → 下一步写 JwtFilter
4. `../../docs/interview/spring/java-spring-01-ioc.md` → 读 `config/` 下所有 @Bean → 理解 IOC 如何管理这些组件

---

## 五、面试高频考点清单

| 考点 | 重要性 | 是否已在 RBAC 代码中落地 |
|---|---|---|
| IOC 三级缓存解决循环依赖 | ⭐⭐⭐ | 否（纯概念题，用面试文档背） |
| AOP JDK/CGLIB 代理选择 | ⭐⭐⭐ | 是（@RestControllerAdvice 底层是 AOP） |
| @Transactional 同类调用失效 | ⭐⭐⭐⭐ | 否（后续 Service 层写事务时验证） |
| JWT vs Session | ⭐⭐⭐⭐⭐ | 是（SecurityConfig STATELESS） |
| CSRF 为什么禁用 | ⭐⭐⭐ | 是（SecurityConfig csrf.disable） |
| 统一响应体设计 | ⭐⭐⭐ | 是（Result<T>） |
| 全局异常处理 | ⭐⭐⭐⭐ | 是（GlobalExceptionHandler） |
| MP 逻辑删除原理 | ⭐⭐⭐⭐⭐ | 是（BaseEntity @TableLogic） |
| MP 乐观锁原理 | ⭐⭐⭐⭐⭐ | 是（BaseEntity @Version） |
| MP 自动填充原理 | ⭐⭐⭐⭐ | 是（AuditingMetaObjectHandler） |
| #{} vs ${} SQL 注入 | ⭐⭐⭐⭐⭐ | 是（UserMapper @Select） |
| RBAC 权限模型设计 | ⭐⭐⭐⭐⭐ | 是（5 张表 + 关联查询） |