# RBAC 项目模块一 & 模块二 — 学习笔记

> 对应 TARGET.md 的"模块一：项目初始化与数据库设计"和"模块二：统一基础设施"。

---

## 需求背景

企业内部系统需要精细化的权限控制：不同角色的用户只能访问和操作被授权的资源。RBAC（Role-Based Access Control）是最常用的权限模型，核心思路是：**用户 → 角色 → 权限**，通过两张关联表实现灵活的多对多关系。

本阶段搭建项目骨架和统一基础设施，为后续 JWT 认证、动态鉴权、RESTful API 打下地基。

---

## 架构思路

```
RBAC 数据模型：

SysUser ←M:N→ SysRole ←M:N→ SysPermission
   │              │                │
   └── sys_user_role ──┘    └── sys_role_permission ──┘
```

各层职责：
- **实体层**：BaseEntity 抽取审计字段 + 乐观锁 + 逻辑删除，所有业务实体继承
- **Mapper 层**：继承 BaseMapper 获得通用 CRUD，UserMapper 补充多表关联查询
- **通用层**：Result 统一响应 + ErrorCode 枚举 + BusinessException + GlobalExceptionHandler
- **配置层**：MybatisPlusConfig（插件链）+ AuditingMetaObjectHandler（自动填充）+ SecurityConfig（最小安全配置）

---

## 代码路径

所有路径相对于项目根目录 `projects/rbac-system/`：

| 文件 | 说明 |
|------|------|
| `src/main/java/.../entity/BaseEntity.java` | 公共基类（审计 + @Version + @TableLogic） |
| `src/main/java/.../entity/SysUser.java` | 用户实体 |
| `src/main/java/.../entity/SysRole.java` | 角色实体（roleCode 兼容 Spring Security ROLE_ 前缀） |
| `src/main/java/.../entity/SysPermission.java` | 权限实体（permCode + resourceUrl + method） |
| `src/main/java/.../entity/SysUserRole.java` | 用户-角色关联 |
| `src/main/java/.../entity/SysRolePermission.java` | 角色-权限关联 |
| `src/main/java/.../mapper/UserMapper.java` | BaseMapper + 角色编码/权限编码关联查询 |
| `src/main/java/.../mapper/RoleMapper.java` | BaseMapper 单表 CRUD |
| `src/main/java/.../mapper/PermissionMapper.java` | BaseMapper 单表 CRUD |
| `src/main/java/.../mapper/UserRoleMapper.java` | BaseMapper 单表 CRUD |
| `src/main/java/.../mapper/RolePermissionMapper.java` | BaseMapper 单表 CRUD |
| `src/main/java/.../common/Result.java` | 统一响应体 Result\<T\> |
| `src/main/java/.../common/ErrorCode.java` | 错误码枚举 |
| `src/main/java/.../common/BusinessException.java` | 业务异常 |
| `src/main/java/.../common/GlobalExceptionHandler.java` | @RestControllerAdvice 全局异常处理 |
| `src/main/java/.../config/MybatisPlusConfig.java` | 分页 + 乐观锁插件注册 |
| `src/main/java/.../config/AuditingMetaObjectHandler.java` | INSERT/UPDATE 审计字段自动填充 |
| `src/main/java/.../config/SecurityConfig.java` | Spring Security 最小配置（BCrypt + STATELESS） |
| `src/main/resources/db/schema.sql` | 5 张表 DDL + 索引 |
| `src/main/resources/db/data.sql` | 种子数据（admin/zhangsan + 角色 + 权限） |
| `src/main/resources/application.yml` | 全局配置 + JWT 配置 |
| `src/main/resources/application-dev.yml` | H2 开发环境 |
| `src/test/java/.../RbacInfrastructureIntegrationTest.java` | 集成测试（20 项） |
| `src/test/java/.../common/ResultTest.java` | Result 单元测试（6 项） |

---

## 核心原理

### 1. BaseEntity 抽取模式

企业系统每张表都需要审计字段。如果每张表手写，容易遗漏。抽取到 BaseEntity，所有实体继承后自动获得审计 + 乐观锁 + 逻辑删除能力。配合 MetaObjectHandler，INSERT/UPDATE 时框架自动回调填充。

**面试追问**：为什么要用 `abstract class` 而不是接口？→ BaseEntity 有字段（状态），不是纯行为定义；abstract class 可以携带 `@Data`、`@TableLogic` 等注解，接口不能。

### 2. 逻辑删除的 SQL 改写机制

`@TableLogic` 不是 AOP，而是 MP 在 SQL 构建时改写：
- `deleteById(id)` → `UPDATE sys_user SET is_deleted=1 WHERE id=? AND is_deleted=0`
- `selectById(id)` → `SELECT ... WHERE id=? AND is_deleted=0`
- 所有查询自动追加 `WHERE is_deleted=0`

**面试追问**：逻辑删除后唯一索引冲突怎么办？→ 联合唯一索引 `(username, is_deleted)`，删除后 is_deleted=1，不影响新用户注册同名。

**绕过方式**：用 `@Select("SELECT * FROM table WHERE id=#{id}")` 手写 SQL，MP 不会改写。

### 3. SecurityConfig 三个关键决策

- **CSRF 禁用**：CSRF 防护基于 Session+Cookie，JWT 在 Header 中传递，不受 CSRF 攻击影响
- **STATELESS**：不创建/不使用 Session，每个请求自带认证信息
- **BCrypt**：自动加盐，每次编码同一密码产生不同哈希，抵抗彩虹表攻击

**面试追问**：为什么不用 MD5+Salt？→ MD5 计算速度快，暴力破解成本低；BCrypt 的 work factor 可调，增加计算成本，安全性强。

### 4. GlobalExceptionHandler 处理链

```
请求异常
  ├── BusinessException → WARN 日志 + HTTP 200 + code!=200
  ├── MethodArgumentNotValidException → HTTP 400 + 字段错误
  ├── AccessDeniedException → HTTP 403
  ├── AuthenticationException → HTTP 401
  └── Exception → ERROR 日志 + HTTP 500（隐藏堆栈）
```

**重要注意**：Filter 层抛出的 Security 异常不会进入 @RestControllerAdvice，需要 AuthenticationEntryPoint / AccessDeniedHandler 处理。后续模块三会实现这两个组件。

**面试追问**：为什么业务异常返回 HTTP 200？→ 前后端约定通过 code 字段判断成功/失败，HTTP 状态码只表达传输层语义。业务异常是可预期的，不是系统错误。

### 5. 插件注册顺序

MybatisPlusInterceptor 内部按顺序执行：
1. PaginationInnerInterceptor（分页，必须最先）
2. OptimisticLockerInnerInterceptor（乐观锁）
3. 其他插件（租户、防全表更新等）

顺序错误会导致 SQL 改写异常。

**面试追问**：为什么分页插件必须最先？→ 分页插件需要在 SQL 末尾追加 LIMIT/OFFSET，如果其他插件先改写 SQL（如乐观锁追加 WHERE version=?），分页插件的位置判断可能出错。

### 6. 乐观锁工作原理

`@Version` + `OptimisticLockerInnerInterceptor` 的协作流程：
1. 查询时 version 正常读取（如 version=0）
2. 更新时拦截器改写 SQL：`UPDATE ... SET version=1 WHERE id=? AND version=0`
3. 如果 DB 中 version 已被其他事务改为 1，WHERE 条件匹配不到 → 0 rows affected → updateById 返回 false
4. entity 的 version 字段被拦截器原地递增为 1

**适用场景**：读多写少（用户资料修改、配置更新）
**不适用场景**：写多冲突高（库存扣减、余额变动）→ 应使用悲观锁或分布式锁

---

## 数据库设计要点

### 5 张核心表

| 表 | 类型 | 核心字段 | 索引策略 |
|---|---|---|---|
| sys_user | 业务主表 | username, password, status, is_deleted | `idx_username(username)`, `idx_status_deleted(status, is_deleted)` |
| sys_role | 业务主表 | role_name, role_code | 主键自增 |
| sys_permission | 业务主表 | perm_code, resource_url, method, parent_id | `idx_perm_code(perm_code)`, `idx_resource(resource_url, method)` |
| sys_user_role | 关联表 | user_id, role_id | `uk_user_role(user_id, role_id)` 联合唯一索引 |
| sys_role_permission | 关联表 | role_id, permission_id | `uk_role_perm(role_id, permission_id)` 联合唯一索引 |

### 索引设计思考

- `idx_status_deleted(status, is_deleted)`：覆盖索引，查询"启用且未删除的用户"可以直接走索引
- `idx_resource(resource_url, method)`：动态鉴权时根据 URL+方法反查权限，高频查询
- 联合唯一索引防止重复分配：同一用户不能拥有同一角色两次

---

## 面试题延伸

1. **为什么业务异常返回 HTTP 200？** → 前后端约定通过 code 判断，HTTP 状态码只表达传输层语义
2. **逻辑删除 vs 物理删除？** → 数据可恢复、关联查询不丢数据、审计追溯、合规要求。但大表定期归档
3. **BCrypt vs MD5/SHA256？** → BCrypt 自动加盐 + 计算成本高（work factor），抗暴力破解
4. **@RestControllerAdvice vs @ControllerAdvice？** → 前者自带 @ResponseBody，REST API 项目用前者
5. **乐观锁 vs 悲观锁？** → 乐观锁适合读多写少（版本号机制），悲观锁适合写多（SELECT FOR UPDATE）
6. **Result<T> 为什么用泛型？** → data 的类型不确定，成功时是业务对象，失败时为 null；泛型让编译器帮你检查类型安全

---

## 练习

1. 给 SysUser 添加手机号唯一索引（考虑逻辑删除场景：联合索引 `(phone, is_deleted)`）
2. 在 GlobalExceptionHandler 中增加 `ConstraintViolationException` 处理（@Validated 在方法参数上的校验）
3. 用 H2 console 验证种子数据：启动应用后访问 `http://localhost:8080/h2-console`
4. 手动测试逻辑删除：deleteById 后用 H2 console 确认 is_deleted=1
5. 写一个测试验证乐观锁并发冲突：两个线程同时更新同一用户的 version

---

## 进度记录

- 2026-05-25：完成模块一 & 模块二
  - 数据库：5 张核心表，索引 + 唯一约束
  - 实体层：BaseEntity（审计 + 乐观锁 + 逻辑删除）+ 5 个实体类
  - Mapper 层：5 个 Mapper 接口（UserMapper 含多表关联查询）
  - 通用层：Result<T> 统一响应、ErrorCode 枚举、BusinessException、GlobalExceptionHandler
  - 配置：MybatisPlusConfig、AuditingMetaObjectHandler、SecurityConfig
  - 环境：H2 开发环境 + 种子数据
  - 测试：20 项集成测试 + 6 项单元测试全部通过