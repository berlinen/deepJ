# RBAC 项目模块五 — API 接口实现学习笔记

> 对应 TARGET.md 的"模块五：API 接口实现（第 15-18 天）"。

---

## 需求背景

模块四实现了动态 RBAC 鉴权（知道"这个 URL 需要哪个权限"），模块五要实现完整的业务 API：

- **用户管理**：增删改查 + 分配角色
- **角色管理**：增删改查 + 分配权限
- **操作日志**：用 AOP 自动记录"谁在什么时间操作了什么"

这是每个企业级项目必须有的三个业务模块，也是 Spring 全家桶综合运用的集中体现。

---

## 架构思路

```
HTTP 请求
  │
  ▼
Controller（UserController / RoleController）
  │  ← 参数校验 @Valid、统一响应 Result<T>、操作日志 @OperationLog
  ▼
Service（UserService / RoleService）
  │  ← 事务管理 @Transactional、业务逻辑、缓存失效
  ▼
Mapper（UserMapper / RoleMapper / ...）
  │  ← MyBatis-Plus CRUD、分页查询
  ▼
DB（H2 / MySQL）

旁路：
  OperationLogAspect（AOP）
  │  ← 拦截所有 @OperationLog 方法
  ▼
  OperationLogMapper → sys_operation_log 表
```

### DTO 分层设计

```
Controller 收到:  UserCreateRequest（前端传来的数据，带校验注解）
Service 操作:     SysUser（Entity，映射数据库字段）
Controller 返回:  UserVO（用户视图对象，不含密码等敏感字段）
分页返回:         PageResult<UserVO>（通用分页包装器）
```

**为什么不直接用 Entity？**
- 安全：避免 `password` 字段意外被序列化到响应中
- 解耦：API 合同（DTO）稳定，数据库字段变化不影响前端
- 灵活：VO 可以包含 Entity 没有的计算字段（如用户拥有的角色列表）

---

## 代码路径

| 文件 | 说明 |
|------|------|
| `dto/UserVO.java` | 用户视图对象（Response），不含密码 |
| `dto/UserCreateRequest.java` | 创建用户请求，含 @Valid 注解 |
| `dto/UserUpdateRequest.java` | 更新用户请求，所有字段可选（Partial Update） |
| `dto/PageQuery.java` | 分页查询参数（page + size + keyword） |
| `dto/RoleVO.java` | 角色视图对象（Response） |
| `dto/RoleCreateRequest.java` | 创建角色请求 |
| `common/PageResult.java` | 通用分页响应包装器 |
| `service/UserService.java` | 用户业务逻辑 |
| `service/RoleService.java` | 角色业务逻辑 |
| `controller/UserController.java` | 用户 CRUD + 分配角色 API |
| `controller/RoleController.java` | 角色 CRUD + 分配权限 API |
| `aspect/OperationLog.java` | 操作日志自定义注解 |
| `aspect/OperationLogAspect.java` | 操作日志 AOP 切面 |
| `entity/SysOperationLog.java` | 操作日志实体（不可变审计日志） |
| `mapper/OperationLogMapper.java` | 操作日志 Mapper |

---

## 知识点一：RESTful API 设计规范

### URL 设计原则

```
GET    /api/v1/users          → 查询用户列表（分页）
GET    /api/v1/users/{id}     → 查询单个用户
POST   /api/v1/users          → 创建用户
PUT    /api/v1/users/{id}     → 更新用户
DELETE /api/v1/users/{id}     → 删除用户
PUT    /api/v1/users/{id}/roles → 分配角色（子资源操作）
```

设计要点：
1. **URL 只含名词，动词体现在 HTTP 方法中**（`/users` 不是 `/getUsers`）
2. **版本号 `/v1/`**：API 版本变化时不影响老客户端
3. **嵌套资源** `/users/{id}/roles`：表明角色是用户的子资源
4. **复数名词** `/users`：资源集合用复数

### HTTP 方法语义

| 方法 | 幂等性 | 描述 | 使用场景 |
|------|--------|------|---------|
| GET | 幂等 | 读取，不修改状态 | 查询列表、查询单个 |
| POST | 非幂等 | 创建新资源 | 新增用户 |
| PUT | 幂等 | 全量更新或替换 | 分配角色（先清后设） |
| PATCH | 非幂等 | 部分更新 | 仅更新部分字段 |
| DELETE | 幂等 | 删除资源 | 删除用户 |

> **面试题**：PUT 和 PATCH 的区别？
> - PUT：全量替换，幂等，适合"先清后设"（如重新分配角色）
> - PATCH：部分更新，本项目 updateUser 虽然用 PUT，但实际实现是 Partial Update（null 字段不更新），严格说应该用 PATCH，这是实际项目中常见的妥协

---

## 知识点二：Bean Validation（@Valid）

### 校验注解速查

```java
// UserCreateRequest.java 核心校验注解
@NotBlank(message = "用户名不能为空")          // 不能为 null、空字符串、纯空格
@Size(min = 3, max = 50)                       // 长度范围
@Pattern(regexp = "^[a-zA-Z0-9_]+$")          // 正则表达式
private String username;

@NotBlank @Size(min = 6, max = 100)            // 密码最短 6 位
private String password;

@Email                                          // 邮件格式
private String email;

@Pattern(regexp = "^1[3-9]\\d{9}$")           // 中国手机号格式
private String phone;
```

### 校验失败后的处理链路

```
Controller 方法参数 @Valid @RequestBody UserCreateRequest req
   │
   ├── 校验通过 → 正常执行方法
   │
   └── 校验失败 → 抛 MethodArgumentNotValidException
                    │
                    └── GlobalExceptionHandler.handleValidation()
                          → 收集所有字段错误
                          → 返回 HTTP 400 + Result.fail(400, "参数校验失败")
```

> **面试题**：为什么返回 HTTP 400 而不是 HTTP 200 + code=400？
>
> 两种流派都有企业采用：
> - **HTTP 400**：更符合 HTTP 语义，前端 axios 拦截器可以统一处理非 2xx 响应
> - **HTTP 200 + code=400**：更方便前端统一处理，不需要 catch 异常
>
> 本项目选 HTTP 400，因为 MethodArgumentNotValidException 确实是"客户端错误"。

### @Validated vs @Valid

```java
@Validated  // 类上加，支持分组校验（Group Validation）
public class UserController {

    public Result<Long> createUser(@Valid @RequestBody UserCreateRequest req) {
        // @Valid：方法参数上加，触发 JSR 380 校验
        // @Validated：类上加，触发分组校验
    }
}
```

---

## 知识点三：分页查询设计

### MyBatis-Plus 分页实现

```java
// UserService.listUsers()
public PageResult<UserVO> listUsers(PageQuery query) {
    // 1. 构建 MP 分页对象
    Page<SysUser> page = new Page<>(query.getPage(), query.getSize());

    // 2. 构建查询条件（模糊搜索）
    LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
            .like(StringUtils.hasText(query.getKeyword()),
                    SysUser::getUsername, query.getKeyword());

    // 3. 执行分页查询（MyBatis-Plus 自动注入 LIMIT/OFFSET）
    Page<SysUser> result = userMapper.selectPage(page, wrapper);

    // 4. 转换 VO（不暴露 Entity 内部细节）
    List<UserVO> voList = result.getRecords().stream()
            .map(this::toVO).collect(Collectors.toList());

    // 5. 封装 PageResult（不暴露 IPage 的 MyBatis-Plus 细节）
    return PageResult.of(voList, result.getTotal(),
            (int) result.getCurrent(), (int) result.getSize());
}
```

### 为什么用 PageResult 而不直接返回 IPage？

```java
// 不好的做法：直接返回 IPage
public IPage<SysUser> listUsers(...) {
    return userMapper.selectPage(page, wrapper);
    // 问题 1: 暴露了 SysUser（含密码字段）
    // 问题 2: IPage 是 MyBatis-Plus 接口，API 合同和框架耦合
    // 问题 3: 替换 MP 时 API 合同也要改
}

// 好的做法：返回自定义 PageResult<VO>
public PageResult<UserVO> listUsers(...) {
    // 屏蔽 IPage 实现细节，只暴露 list/total/page/size
    return PageResult.of(voList, result.getTotal(), ...);
}
```

### 深分页问题

```sql
-- 当 page=1000, size=20 时，实际 SQL：
SELECT * FROM sys_user LIMIT 19980, 20;
-- 问题：MySQL 要扫描 19980 行才能丢弃，非常慢

-- 优化方案（游标分页）：
SELECT * FROM sys_user WHERE id > #{lastId} LIMIT 20;
-- 用上一页最后一行的 ID 作为游标，不需要回翻
```

本项目使用简单分页（适合管理系统，不需要游标分页）。

---

## 知识点四：Service 层事务设计

### @Transactional 最佳实践

```java
// 读操作：readOnly=true 提示数据库优化（如 MySQL 主从，读走从库）
@Transactional(readOnly = true)
public PageResult<UserVO> listUsers(PageQuery query) { ... }

// 写操作：rollbackFor = Exception.class（默认只回滚 RuntimeException）
@Transactional(rollbackFor = Exception.class)
public Long createUser(UserCreateRequest req) { ... }
```

> **面试题**：@Transactional 默认回滚哪些异常？
>
> 默认只回滚 `RuntimeException` 和 `Error`。
> 如果方法抛出 `IOException`（Checked Exception），默认**不回滚**！
> 所以写操作必须加 `rollbackFor = Exception.class`，这是企业规范。

### 分配角色的事务模式：先删后插

```java
// UserService.assignRoles()
@Transactional(rollbackFor = Exception.class)
public void assignRoles(Long userId, List<Long> roleIds) {
    // 1. 删除该用户所有旧角色
    userRoleMapper.delete(
        new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId)
    );

    // 2. 批量插入新角色
    for (Long roleId : roleIds) {
        SysUserRole ur = new SysUserRole();
        ur.setUserId(userId);
        ur.setRoleId(roleId);
        userRoleMapper.insert(ur);
    }

    // 3. 清除该用户的权限缓存（让下次请求重新查 DB）
    userPermissionService.clearUserPermCache(userId);
}
```

> **为什么不做 diff 更新（只新增/删除变化的部分）？**
> - 先删后插更简单，代码量少，不容易出 Bug
> - 操作频率低（管理员操作），性能不是瓶颈
> - 外键约束（唯一索引）已经保证数据完整性
>
> 这是 RBAC 分配操作的**标准企业实践**。

---

## 知识点五：自定义注解

### @OperationLog 注解定义解析

```java
@Target(ElementType.METHOD)           // 只能标注在方法上
@Retention(RetentionPolicy.RUNTIME)   // 运行时保留（AOP 需要反射读取）
@Documented                           // 出现在 JavaDoc 中
public @interface OperationLog {
    String module() default "";       // 模块名，如"用户管理"
    String action() default "";       // 操作名，如"创建用户"
}
```

### 三个元注解详解

| 元注解 | 作用 | 常见值 |
|--------|------|--------|
| `@Target` | 控制注解能标注在哪里 | METHOD / TYPE / FIELD / PARAMETER |
| `@Retention` | 控制注解保留到哪个阶段 | SOURCE（编译期）/ CLASS（字节码）/ RUNTIME（运行时） |
| `@Documented` | 是否出现在 JavaDoc 中 | 无参数，加了就生效 |

> **面试题**：为什么必须用 RUNTIME？
>
> AOP 切面在运行时通过反射 `method.getAnnotation(OperationLog.class)` 读取注解信息。
> 如果用 CLASS（字节码级别），运行时 JVM 不保留注解信息，反射读不到，AOP 无法工作。

---

## 知识点六：Spring AOP 操作日志切面

### @Around 通知完整代码解析

```java
// OperationLogAspect.java 核心逻辑

// Pointcut：拦截所有标注了 @OperationLog 的方法
// @annotation(operationLog) 同时将注解实例绑定到参数，避免再次反射
@Around("@annotation(operationLog)")
public Object around(ProceedingJoinPoint pjp, OperationLog operationLog) throws Throwable {
    long startTime = System.currentTimeMillis();
    Object result = null;
    Throwable error = null;
    try {
        result = pjp.proceed();    // 执行被拦截方法（proceed 相当于放行）
        return result;
    } catch (Throwable t) {
        error = t;
        throw t;                   // 必须重新抛出，否则 Controller 收不到异常
    } finally {
        // finally 块保证无论成功还是失败都会记录日志
        saveLog(pjp, operationLog, error, System.currentTimeMillis() - startTime);
    }
}

private void saveLog(...) {
    try {
        // 日志保存逻辑
        logMapper.insert(log);
    } catch (Exception e) {
        // 关键：日志失败不能影响主流程！
        // 日志是旁路功能，不能因为日志存储故障导致业务接口失败
        log.error("操作日志保存失败", e);
    }
}
```

### 四种 AOP 通知类型对比

| 通知类型 | 执行时机 | 能修改返回值？ | 能捕获异常？ |
|---------|----------|--------------|------------|
| `@Before` | 方法执行前 | 否 | 否 |
| `@After` | 方法执行后（finally 语义） | 否 | 否（异常已传播） |
| `@AfterReturning` | 方法正常返回后 | 可以 | 否（异常方法不触发） |
| `@AfterThrowing` | 方法抛异常后 | 否 | 可以记录 |
| `@Around` | 完全包裹（最强） | 可以 | 可以（捕获+重抛） |

> **为什么操作日志用 @Around 而不是 @After？**
>
> 因为需要计算执行耗时（`costMs`），必须在方法执行前记录开始时间，在方法执行后计算差值。
> @After 只能在方法后执行，拿不到方法开始时间。@Around 可以完整包裹方法，同时拿到开始时间、结束时间和异常信息。

### Pointcut 表达式语法

```java
// 常见的切点表达式
@Pointcut("execution(* com.deepjava.rbacsystem.controller.*.*(..))")
// execution：匹配方法执行连接点
// 第一个 *：任意返回类型
// com.deepjava.rbacsystem.controller.*：controller 包下任意类
// .*(..)：任意方法名，任意参数

@Pointcut("@annotation(com.deepjava.rbacsystem.aspect.OperationLog)")
// @annotation：匹配标注了指定注解的方法（本项目使用这种）

@Pointcut("within(@org.springframework.stereotype.Service *)")
// within：匹配指定类型内的所有方法
```

---

## 知识点七：@PreAuthorize vs DynamicAuthorizationManager

### 本项目为什么不用 @PreAuthorize？

```java
// 看起来很直觉的写法（实际上在本项目不工作）：
@GetMapping
@PreAuthorize("hasAuthority('user:list')")
public Result<PageResult<UserVO>> listUsers(...) { }

// 为什么 403？
// JwtAuthenticationFilter 从 JWT 中提取 authorities：
List<String> roles = claims.get("roles", List.class);  // ["ROLE_ADMIN"]
// JWT 只存了角色（ROLE_ADMIN），没有存权限编码（user:list）
// hasAuthority('user:list') 在 GrantedAuthority 列表里找不到 "user:list"
// → 403 Forbidden
```

### 两种方案对比

| 特性 | @PreAuthorize | DynamicAuthorizationManager |
|------|--------------|----------------------------|
| 权限存储位置 | JWT claims 中 | 数据库 + 缓存 |
| 动态生效 | 不支持（改代码才能改权限） | 支持（改 DB 立即生效） |
| 代码侵入 | 需要在每个方法加注解 | Controller 不需要权限注解 |
| 适用场景 | 权限固定、简单项目 | 权限动态变化、企业 RBAC 系统 |
| JWT 设计 | JWT 需要包含 permission codes | JWT 只包含 roles，足够 |

> **面试题**：你们项目用的是 @PreAuthorize 还是自定义 AuthorizationManager？为什么？
>
> 用的是自定义 `DynamicAuthorizationManager`。因为权限配置存储在数据库中，运营人员可以在后台动态修改权限（无需修改代码重启服务）。@PreAuthorize 是编译时硬编码，不满足"动态权限"的需求。

---

## 知识点八：操作日志设计

### SysOperationLog 为什么不继承 BaseEntity？

```java
// BaseEntity 有：version（乐观锁）+ is_deleted（逻辑删除）+ updatedAt/updatedBy
// 操作日志是不可变的审计记录：
// - 不需要更新（不可改）→ 不需要 updatedAt/updatedBy/version
// - 不应该删除（审计要求）→ 不需要 is_deleted
// - 日志记录一次即永久 → 只需要 createdAt

// 如果继承 BaseEntity，会多出 4 个无意义字段，还需要手动关闭乐观锁
@TableName("sys_operation_log")
public class SysOperationLog {    // 不继承 BaseEntity
    private Long id;
    private String operator;      // 操作人用户名
    private String module;        // 模块（如"用户管理"）
    private String action;        // 操作（如"创建用户"）
    private String method;        // 方法签名
    private String params;        // 请求参数（JSON）
    private String result;        // 执行结果（SUCCESS/FAIL:xxx）
    private Long costMs;          // 耗时（毫秒）
    private LocalDateTime createdAt; // 记录时间（不用自动填充，手动设置）
}
```

### 异步日志 vs 同步日志

| 方案 | 优点 | 缺点 |
|------|------|------|
| 同步写（本项目） | 简单，保证时序 | 日志 IO 增加接口延迟 |
| @Async 异步写 | 不影响接口性能 | 需要线程池管理，日志可能丢失 |
| MQ 异步写（生产推荐） | 削峰填谷，可靠性高 | 架构复杂度高 |

本项目用同步写，适合学习和小规模项目。生产环境推荐 @Async + 异步线程池，或 MQ 解耦。

---

## 面试高频题目

### Q1：分页接口如何防止深分页攻击？

分页接口如果没有 `size` 上限，客户端可以发送 `size=999999`，一次查询大量数据，拖垮数据库。

```java
// PageQuery.java 防御措施
@Min(1) @Max(100)  // size 最大 100，超过则校验失败
int size = 20;
```

生产环境还应该：
1. 接口级别限流（如 Bucket4j / 网关 Rate Limiting）
2. 数据库查询加超时（`statement-timeout`）

### Q2：Service 层的 toVO() 方法有什么性能问题？

```java
// UserService.toVO() 中包含：
List<SysRole> roles = roleMapper.selectRolesByUserId(user.getId());
```

当 listUsers 返回 20 条记录时，会触发 **1 + 20 = 21 次 SQL 查询**（N+1 问题）。

解决方案：
1. **IN 查询批量加载**：一次查出所有 user_id 对应的角色，在内存中组装
2. **JOIN 查询**：写一条多表 JOIN 的 SQL 直接返回带角色信息的 UserVO
3. **接受现状**：管理系统 QPS 低，N+1 问题影响不大

本项目为简单起见保留 N+1 模式，实际项目中应采用批量加载优化。

### Q3：@Transactional 在哪些情况下会失效？

1. **同类调用**：`this.method()` 不走代理，事务拦截器不执行
   ```java
   @Service
   class UserService {
       public void a() { this.b(); }  // b() 的事务不生效
       @Transactional void b() { }
   }
   ```
2. **方法非 public**：Spring AOP 代理只拦截 public 方法
3. **Checked Exception 未配置 rollbackFor**：默认不回滚 IOException 等受检异常
4. **Bean 未被 Spring 管理**：new UserService() 不走 Spring 代理
5. **多线程**：子线程的事务与父线程独立

### Q4：如何实现操作日志的敏感字段脱敏？

```java
// 记录日志时，密码字段不应该原文存储
private String maskSensitiveParams(Object[] args) {
    String json = JSON.toJSONString(args);
    // 正则替换 password 字段的值
    return json.replaceAll("\"password\":\"[^\"]+\"", "\"password\":\"***\"");
}
```

生产环境可以用 Jackson 的 `@JsonProperty(access = WRITE_ONLY)` 注解，或自定义序列化器。

### Q5：AOP 切面执行顺序如何控制？

```java
// 当多个切面同时拦截同一个方法时，用 @Order 控制顺序
@Aspect
@Component
@Order(1)  // 数字越小，优先级越高（最外层）
public class OperationLogAspect { }

@Aspect
@Component
@Order(2)
public class PerformanceAspect { }

// 执行顺序（类似同心圆）：
// OperationLogAspect.before → PerformanceAspect.before
//   → 实际方法执行
// PerformanceAspect.after → OperationLogAspect.after
```

---

## 企业实践总结

### 本模块体现的企业标准

1. **DTO 分层**：Entity ≠ VO ≠ Request，三者分离是企业代码的基本规范
2. **统一分页包装器**：PageResult<T> 屏蔽框架细节，API 合同稳定
3. **先删后插**：权限分配场景的标准实现方式，代码简洁，数据一致
4. **操作日志不影响主流程**：saveLog() 的 try-catch 是保护主流程的关键防线
5. **不在 JWT 中存权限编码**：权限频繁变化，放 JWT 会有缓存失效问题，放 DB+缓存更灵活
6. **参数校验返回 HTTP 400**：客户端错误用 4xx，服务端错误用 5xx，符合 HTTP 语义

### 可以继续扩展的方向

1. **异步操作日志**：改为 `@Async` + 线程池，或接入消息队列（RabbitMQ/Kafka）
2. **分布式环境下的缓存**：将 ConcurrentHashMap 替换为 Redis（模块四已有 PermissionCacheService 示例）
3. **参数校验分组**：`@Validated(Create.class)` / `@Validated(Update.class)` 实现创建/更新不同校验规则
4. **接口幂等性**：POST 请求加幂等 Token，防止重复提交
5. **软删除安全删除前检查**：删除角色前检查是否有用户绑定，防止孤立数据

---

## 本模块新增文件清单

```
src/main/java/com/deepjava/rbacsystem/
├── aspect/
│   ├── OperationLog.java           ← 自定义操作日志注解
│   └── OperationLogAspect.java     ← @Around AOP 切面
├── controller/
│   ├── UserController.java         ← 升级：完整 CRUD + 分配角色
│   └── RoleController.java         ← 新增：角色 CRUD + 分配权限
├── dto/
│   ├── UserVO.java                 ← 用户视图对象
│   ├── UserCreateRequest.java      ← 创建请求（含校验注解）
│   ├── UserUpdateRequest.java      ← 更新请求（字段可选）
│   ├── PageQuery.java              ← 分页参数
│   ├── RoleVO.java                 ← 角色视图对象
│   └── RoleCreateRequest.java      ← 角色创建请求
├── entity/
│   └── SysOperationLog.java        ← 操作日志实体（不可变）
├── mapper/
│   └── OperationLogMapper.java     ← 操作日志 Mapper
├── service/
│   ├── UserService.java            ← 用户业务逻辑
│   └── RoleService.java            ← 角色业务逻辑
└── common/
    └── PageResult.java             ← 通用分页响应包装器

src/test/java/com/deepjava/rbacsystem/
└── controller/
    ├── UserControllerTest.java     ← 用户 API 集成测试（12 项）
    └── RoleControllerTest.java     ← 角色 API 集成测试（11 项）

src/main/resources/db/
├── schema.sql                      ← 新增 sys_operation_log 表
└── data.sql                        ← 新增 user:assign-role 权限（id=6）
```

---

## 练习

1. **实现 PermissionController**（`/api/v1/permissions`）：参照 RoleController 实现权限的增删改查
2. **操作日志异步化**：给 `OperationLogAspect.saveLog()` 加 `@Async`，配置一个 3 线程的固定线程池
3. **批量查询消除 N+1**：修改 `UserService.listUsers()`，用 IN 查询一次性加载所有用户的角色，而不是 N 次单独查询
4. **参数校验分组**：给 `UserCreateRequest` 和 `UserUpdateRequest` 分别创建 `Create.class` / `Update.class` 分组标记，并在 Controller 中用 `@Validated` 指定分组
