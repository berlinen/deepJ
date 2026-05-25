# 阶段七：Spring 全家桶 — 学习目标与计划

> **定位**：Spring 是 Java 企业开发的绝对核心。IOC/AOP 是底层哲学，Boot/MVC/Security 是工程实践。不懂 Spring 原理就是 CRUD Boy。
> **预计周期**：4 周（每日 4 小时）
> **对应项目**：projects/rbac-system（完整 Spring Boot 实现）、projects/mall-system（多模块 Spring 应用）

---

## 总体目标

完成本阶段后，你必须能做到：
- 解释 Spring IOC 容器的工作原理，说清 Bean 的生命周期
- 手写一个简单的 AOP 实现，理解动态代理的原理
- 独立搭建 Spring Boot 项目，配置多环境、自定义 Starter
- 用 Spring Security + JWT 实现完整的认证授权体系
- 通过大厂 Spring 专项面试（IOC/AOP/事务/Security 方向）

---

## 模块一：Spring IOC 深度（第 1-5 天）

### 必须掌握
- **IOC 容器本质**：控制反转，依赖注入，对象的创建权交给容器
- **Bean 生命周期**（必须背）：
  1. 实例化（Constructor）
  2. 属性填充（populateBean，@Autowired）
  3. BeanNameAware / BeanFactoryAware 回调
  4. BeanPostProcessor#postProcessBeforeInitialization
  5. InitializingBean#afterPropertiesSet / @PostConstruct
  6. BeanPostProcessor#postProcessAfterInitialization
  7. 使用
  8. DisposableBean#destroy / @PreDestroy
- **依赖注入方式**：构造器注入（推荐）、setter 注入、字段注入（@Autowired，不推荐）
- **Bean 作用域**：singleton（默认）、prototype、request、session、application
- **循环依赖**：三级缓存解决（singletonObjects、earlySingletonObjects、singletonFactories）
- **BeanDefinition**：Bean 的元数据描述，BeanDefinitionRegistry 注册
- **常用注解**：
  - `@Component`、`@Service`、`@Repository`、`@Controller`
  - `@Configuration`、`@Bean`（Java Config）
  - `@Autowired`、`@Qualifier`、`@Primary`、`@Lazy`
  - `@Conditional`：条件化 Bean 注册
  - `@Import`、`@ImportResource`

### 实战任务
```java
// 任务 1：手写简版 IOC 容器
// 实现以下功能：
// - 扫描指定包下所有 @Component 注解的类
// - 实例化并缓存到 Map<String, Object> 容器中
// - 处理 @Autowired 字段注入（反射）
// - 支持 getBean(String name) 和 getBean(Class<T> type)
// 约 100 行代码，理解 IOC 的本质

// 任务 2：BeanPostProcessor 实现日志切面
// 自定义 LogBeanPostProcessor implements BeanPostProcessor
// 在 postProcessAfterInitialization 中，对有 @Loggable 注解的 Bean
// 返回 JDK 动态代理包装后的对象，实现方法调用日志

// 任务 3：分析循环依赖解决过程
// 创建 A 依赖 B，B 依赖 A 的场景
// 在三级缓存关键节点打断点，观察对象创建过程
// 画出三级缓存的时序图

// 任务 4：自定义 @ConditionalOnProperty 实现
// 当 application.properties 中某个 key 为指定值时，才注册对应 Bean
// 实现 @EnableFeature + Condition 接口
```

### 面试题
1. Spring IOC 和 DI 是什么关系？
2. Spring Bean 的生命周期是什么？`@PostConstruct` 和 `InitializingBean` 的执行顺序？
3. Spring 如何解决循环依赖？为什么构造器注入无法解决循环依赖？
4. `@Autowired` 和 `@Resource` 的区别？
5. `BeanFactory` 和 `ApplicationContext` 的区别？

---

## 模块二：Spring AOP 深度（第 6-8 天）

### 必须掌握
- **AOP 核心概念**：
  - Aspect（切面）、Pointcut（切点）、Advice（通知）、JoinPoint（连接点）、Weaving（织入）
  - 五种通知类型：`@Before`、`@After`、`@AfterReturning`、`@AfterThrowing`、`@Around`
- **动态代理两种方式**：
  - **JDK 动态代理**：基于接口，`Proxy.newProxyInstance` + `InvocationHandler`
  - **CGLIB**：基于子类继承，无需接口，`final` 类无法代理
  - Spring 选择策略：有接口用 JDK，无接口用 CGLIB（Spring Boot 2.x 默认全用 CGLIB）
- **切点表达式**：`execution`、`within`、`@annotation`、`@within`
- **代理失效场景**：同类内部方法调用（`this.method()`），`@Transactional` 失效原理

### 实战任务
```java
// 任务 1：手写 JDK 动态代理（不用 Spring）
// 实现一个简单的事务代理：
// - 方法执行前 begin transaction
// - 方法正常返回后 commit
// - 方法抛出异常后 rollback
// 理解 InvocationHandler.invoke() 的执行流程

// 任务 2：用 Spring AOP 实现以下切面
// @OperationLog：记录操作日志（操作人、操作时间、方法名、参数、返回值）
// @RateLimit：接口限流（滑动窗口算法，存储到 Redis）
// @ApiCacheAble：方法结果缓存（以参数为 key，存储到 Redis）

// 任务 3：复现 @Transactional 失效场景并修复
// 场景 1：同类方法互调（用 AopContext.currentProxy() 解决）
// 场景 2：方法非 public
// 场景 3：异常被 catch 吞掉
// 场景 4：多线程下事务传播
```

### 面试题
1. Spring AOP 和 AspectJ 的区别？
2. JDK 动态代理和 CGLIB 的区别？Spring 如何选择？
3. `@Transactional` 为什么在同类调用时失效？如何解决？
4. AOP 的通知执行顺序是什么？`@Around` 如何控制方法执行？
5. `@Transactional` 的传播行为有哪些？`REQUIRED` 和 `REQUIRES_NEW` 的区别？

---

## 模块三：Spring Boot 自动配置（第 9-11 天）

### 必须掌握
- **自动配置原理**：
  - `@SpringBootApplication` = `@Configuration` + `@ComponentScan` + `@EnableAutoConfiguration`
  - `@EnableAutoConfiguration` → `AutoConfigurationImportSelector`
  - 读取 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`（Boot 3.x）
  - `@ConditionalOnClass`、`@ConditionalOnMissingBean`、`@ConditionalOnProperty` 控制装配
- **配置绑定**：`@ConfigurationProperties` + `@EnableConfigurationProperties`
- **多环境配置**：`application-{profile}.yml`，`@Profile`，`spring.profiles.active`
- **Actuator**：`/health`、`/info`、`/metrics`、`/env` 端点，自定义 Health Indicator
- **自定义 Starter 三步**：
  1. 编写自动配置类
  2. 配置 `META-INF/spring/*.imports`
  3. 打包为独立 jar

### 实战任务
```java
// 任务 1：自定义 rbac-spring-boot-starter
// 功能：引入 starter 后，自动注册 JwtTokenFilter 和 PermissionCache
// 通过 @ConditionalOnProperty 控制是否启用
// 通过 @ConfigurationProperties 读取 jwt.secret、jwt.expire 配置
// 在 rbac-system 中引入并验证

// 任务 2：分析 DataSourceAutoConfiguration 的工作原理
// 跟踪：@ConditionalOnClass(DataSource.class)
//       → DataSourceProperties 配置绑定
//       → 创建 HikariDataSource
// 理解条件装配的完整流程

// 任务 3：实现自定义 Actuator Endpoint
// 暴露 /actuator/permissions 端点
// 返回当前系统中所有权限定义的 JSON 列表
// 加上 Spring Security 保护（只有 ADMIN 角色可访问）
```

### 面试题
1. Spring Boot 自动配置的原理是什么？如何自定义 Starter？
2. `@SpringBootApplication` 注解做了什么？
3. Spring Boot 如何读取配置？优先级顺序是什么？
4. 如何实现多环境配置？Profile 的激活方式有哪些？
5. Actuator 是什么？生产环境应该暴露哪些端点？

---

## 模块四：Spring MVC 与接口规范（第 12-14 天）

### 必须掌握
- **请求处理流程**：`DispatcherServlet` → `HandlerMapping` → `HandlerAdapter` → `Handler` → `ViewResolver`
- **常用注解**：`@RestController`、`@RequestMapping`、`@PathVariable`、`@RequestBody`、`@ResponseBody`
- **参数解析**：`@RequestParam`、`@ModelAttribute`、`@RequestHeader`、`@CookieValue`
- **统一响应体**：封装 `Result<T>`，成功/失败均返回标准格式
- **全局异常处理**：`@ControllerAdvice` + `@ExceptionHandler`
- **数据校验**：`@Valid` / `@Validated` + `@NotNull`、`@Size`、`@Pattern`，自定义 Validator
- **文件上传**：`MultipartFile`，配置 `spring.servlet.multipart.max-file-size`
- **跨域处理**：`@CrossOrigin`、全局 `CorsConfigurationSource`

### 实战任务
```java
// 任务 1：为 RBAC 系统实现标准 RESTful API
// 设计 URL：/api/v1/users、/api/v1/roles、/api/v1/permissions
// 统一响应格式：{ code: 200, data: {}, message: "success" }
// 统一异常处理：业务异常、参数校验异常、系统异常分别处理
// 分页查询：PageRequest + PageResult<T>

// 任务 2：实现接口参数校验
// 自定义 @PhoneNumber 校验注解（正则表达式）
// 在 UserCreateRequest 中使用
// 校验失败时返回 400 + 具体字段错误信息

// 任务 3：实现接口版本管理
// 支持 /api/v1/xxx 和 /api/v2/xxx 路由
// 自定义 @ApiVersion 注解 + HandlerMapping
```

---

## 模块五：Spring Security + JWT（第 15-21 天，重点）

### 必须掌握
- **认证流程**：`UsernamePasswordAuthenticationFilter` → `AuthenticationManager` → `UserDetailsService` → `UserDetails`
- **授权流程**：`FilterSecurityInterceptor` → `AccessDecisionManager` → `AccessDecisionVoter`
- **JWT 认证体系**：
  - 登录：验证账号密码 → 生成 Access Token（15min）+ Refresh Token（7d）
  - 请求：携带 Bearer Token → 解析 → 验证 → 注入 SecurityContext
  - 刷新：Refresh Token 换新 Access Token
- **权限控制**：`@PreAuthorize("hasRole('ADMIN')")`、`@PostAuthorize`、`@Secured`
- **密码加密**：`BCryptPasswordEncoder`（不可逆，含 salt）
- **CSRF 防护**：REST API 通常关闭（无 Session），前后端分离场景

### 实战任务
```java
// 任务 1：实现完整的 JWT 认证授权体系
// JwtUtils：生成/解析/验证 Token（HMAC-SHA256）
// JwtAuthenticationFilter：每次请求解析 Token，注入 SecurityContext
// UserDetailsServiceImpl：从数据库加载用户 + 权限列表
// 登录接口：POST /auth/login → 返回 access_token + refresh_token
// 刷新接口：POST /auth/refresh → 验证 refresh_token → 返回新 access_token

// 任务 2：基于 RBAC 的动态权限控制
// 不用硬编码权限，从数据库动态加载
// 实现 FilterInvocationSecurityMetadataSource：根据请求 URL 查询所需权限
// 实现 AccessDecisionManager：验证当前用户是否有对应权限
// 支持权限热更新（修改数据库后无需重启）

// 任务 3：接口安全加固
// 接口防重放：Redis 存储 nonce，请求携带 timestamp + nonce
// 限流保护：基于 Redis 的滑动窗口限流（每 IP 每分钟最多 100 次）
// 敏感接口加密：AES 加密请求体（可选）

// 核心代码框架：
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);
        if (StringUtils.hasText(token) && jwtUtils.validateToken(token)) {
            Authentication auth = jwtUtils.getAuthentication(token);
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        filterChain.doFilter(request, response);
    }
}
```

### 面试题
1. Spring Security 的认证流程是什么？
2. JWT 和 Session 的区别？JWT 的优缺点？
3. `@PreAuthorize` 和 `@Secured` 的区别？
4. Spring Security 的 CSRF 防护原理是什么？REST API 为什么可以关闭？
5. 如何实现动态权限控制（权限从数据库加载）？

---

## 模块六：MyBatis-Plus（第 22-23 天）

### 必须掌握
- **基础 CRUD**：`BaseMapper<T>`、`IService<T>`、`ServiceImpl<M, T>`
- **条件构造器**：`QueryWrapper`、`LambdaQueryWrapper`（推荐，类型安全）
- **分页插件**：`MybatisPlusInterceptor` + `PaginationInnerInterceptor`，`Page<T>` 对象
- **逻辑删除**：`@TableLogic`，自动过滤 `is_deleted = 0`
- **自动填充**：`@TableField(fill = FieldFill.INSERT)` + `MetaObjectHandler`
- **乐观锁插件**：`@Version` + `OptimisticLockerInnerInterceptor`
- **代码生成**：MyBatis-Plus Generator 生成 Entity/Mapper/Service/Controller

### 实战任务
```java
// 任务 1：用 MyBatis-Plus 完整实现 RBAC 数据访问层
// UserMapper extends BaseMapper<SysUser>
// UserServiceImpl extends ServiceImpl<UserMapper, SysUser>
// 复杂查询（关联多表）用 XML 手写，简单查询用 LambdaQueryWrapper
// 分页查询：Page<SysUser> selectPage(IPage<SysUser> page, LambdaQueryWrapper<SysUser> wrapper)

// 任务 2：实现通用基础字段自动填充
// BaseEntity：id、createdAt、updatedAt、createdBy、updatedBy、isDeleted
// MetaObjectHandler：在 insert 时填充 createdAt/createdBy，update 时填充 updatedAt/updatedBy
// 从 SecurityContextHolder 中获取当前用户

// 任务 3：MyBatis 慢 SQL 监控
// 自定义 Interceptor：统计每条 SQL 的执行时间
// 超过 500ms 打印告警日志（SQL 语句 + 参数 + 耗时）
```

### 面试题
1. MyBatis 和 MyBatis-Plus 的区别？
2. `#{}` 和 `${}` 的区别？为什么 `${}` 有 SQL 注入风险？
3. MyBatis 的一级缓存和二级缓存是什么？有什么问题？
4. MyBatis-Plus 如何实现逻辑删除？自动过滤的原理是什么？

---

## 完成标准（自测 Checklist）

- [x] 能手写简版 IOC 容器（扫描 + 注入 + getBean）
- [ ] 能解释 Bean 生命周期，画出时序图
- [x] AOP 切面已实现：操作日志、限流、缓存
- [ ] JWT 认证授权体系完整运行，接口权限可控（`learning/spring` 已完成最小闭环，RBAC 数据库动态权限待接入）
- [ ] RBAC 系统 RESTful API 完成，统一响应 + 全局异常处理（`learning/spring` 已完成 MVC 示例，RBAC 项目待接入）
- [x] MyBatis-Plus CRUD 操作全部实现，分页查询正常
- [ ] 能不看资料回答本阶段所有面试题

### 进度记录

- 2026-05-20：完成模块五 Security/JWT 最小闭环。
  - 代码：`learning/spring/src/main/java/learning/spring/security/**`
  - 测试：`learning/spring/src/test/java/learning/spring/security/**`
  - 笔记：`docs/notes/spring/2026-05-20-security-jwt-learning.md`

- 2026-05-25：完成模块六 MyBatis-Plus 全部实战任务。
  - 代码：`learning/spring/src/main/java/learning/spring/mybatis/**`
    - `entity/BaseEntity.java`：审计字段 + 乐观锁 + 逻辑删除
    - `entity/SysUser.java`：用户实体，继承 BaseEntity
    - `mapper/SysUserMapper.java`：BaseMapper 通用 CRUD
    - `service/SysUserService.java` + `SysUserServiceImpl.java`：ServiceImpl + LambdaQueryWrapper
    - `handler/AuditingMetaObjectHandler.java`：insert/update 审计字段自动填充
    - `interceptor/SlowSqlInterceptor.java`：慢 SQL 监控拦截器
    - `config/MybatisPlusConfig.java`：分页插件 + 乐观锁插件
  - 测试：`learning/spring/src/test/java/learning/spring/mybatis/MybatisPlusLearningTest.java`（16 项测试全部通过）
  - 覆盖：BaseMapper CRUD、LambdaQueryWrapper、分页查询、逻辑删除、乐观锁版本递增、自动填充、慢 SQL 拦截器
  - 说明：`AuthControllerSecurityIntegrationTest` 5 项错误为模块五预存在问题（JwtTokenService 构造器），非模块六引入

---

## 预期产出文件

```
projects/rbac-system/src/main/java/
├── config/
│   ├── SecurityConfig.java
│   ├── MyBatisPlusConfig.java
│   └── WebMvcConfig.java
├── security/
│   ├── JwtUtils.java
│   ├── JwtAuthenticationFilter.java
│   ├── UserDetailsServiceImpl.java
│   └── DynamicSecurityMetadataSource.java
├── aspect/
│   ├── OperationLogAspect.java
│   └── RateLimitAspect.java
├── common/
│   ├── Result.java
│   ├── PageResult.java
│   └── GlobalExceptionHandler.java
└── handler/
    └── MetaObjectHandler.java
```
