# RBAC 项目：项目初始化 + 统一基础设施（模块一 & 模块二）

## 需求背景

企业内部系统需要精细化的权限控制：不同角色的用户只能访问和操作被授权的资源。RBAC（Role-Based Access Control）是最常用的权限模型，核心思路是：用户 → 角色 → 权限，通过两张关联表实现灵活的多对多关系。

本阶段搭建项目骨架和统一基础设施，为后续 JWT 认证、动态鉴权、RESTful API 打下地基。

## 架构思路

```
RBAC 数据模型：

SysUser ←M:N→ SysRole ←M:N→ SysPermission
   │              │                │
   └── sys_user_role ──┘    └── sys_role_permission ──┘
```

- **实体层**：BaseEntity 抽取审计字段 + 乐观锁 + 逻辑删除，所有业务实体继承
- **Mapper 层**：继承 BaseMapper 获得通用 CRUD，UserMapper 补充多表关联查询
- **通用层**：Result 统一响应 + ErrorCode 枚举 + BusinessException + GlobalExceptionHandler
- **配置层**：MybatisPlusConfig（插件链）+ AuditingMetaObjectHandler（自动填充）+ SecurityConfig（最小安全配置）

## 代码路径

| 文件 | 说明 |
|------|------|
| `projects/rbac-system/src/main/java/.../entity/BaseEntity.java` | 公共基类（审计 + @Version + @TableLogic） |
| `.../entity/SysUser.java` | 用户实体 |
| `.../entity/SysRole.java` | 角色实体（roleCode 兼容 Spring Security ROLE_ 前缀） |
| `.../entity/SysPermission.java` | 权限实体（permCode + resourceUrl + method） |
| `.../entity/SysUserRole.java` | 用户-角色关联 |
| `.../entity/SysRolePermission.java` | 角色-权限关联 |
| `.../mapper/UserMapper.java` | BaseMapper + 角色编码/权限编码关联查询 |
| `.../common/Result.java` | 统一响应体 Result\<T\> |
| `.../common/ErrorCode.java` | 错误码枚举 |
| `.../common/BusinessException.java` | 业务异常 |
| `.../common/GlobalExceptionHandler.java` | @RestControllerAdvice 全局异常处理 |
| `.../config/MybatisPlusConfig.java` | 分页 + 乐观锁插件注册 |
| `.../config/AuditingMetaObjectHandler.java` | INSERT/UPDATE 审计字段自动填充 |
| `.../config/SecurityConfig.java` | Spring Security 最小配置（BCrypt + STATELESS） |
| `.../resources/db/schema.sql` | 5 张表 DDL + 索引 |
| `.../resources/db/data.sql` | 种子数据（admin/zhangsan + 角色 + 权限） |
| `.../resources/application.yml` | 全局配置 + JWT 配置 |
| `.../resources/application-dev.yml` | H2 开发环境 |

## 核心原理

### 1. BaseEntity 抽取模式
企业系统每张表都需要审计字段。如果每张表手写，容易遗漏。抽取到 BaseEntity，所有实体继承后自动获得审计 + 乐观锁 + 逻辑删除能力。配合 MetaObjectHandler，INSERT/UPDATE 时框架自动回调填充。

### 2. 逻辑删除的 SQL 改写机制
`@TableLogic` 不是 AOP，而是 MP 在 SQL 构建时改写：
- `deleteById(id)` → `UPDATE sys_user SET is_deleted=1 WHERE id=? AND is_deleted=0`
- `selectById(id)` → `SELECT ... WHERE id=? AND is_deleted=0`
- 所有查询自动追加 `WHERE is_deleted=0`

面试追问：逻辑删除后唯一索引冲突怎么办？→ 联合唯一索引 `(username, is_deleted)`，删除后 is_deleted=1，不影响新用户注册同名。

### 3. SecurityConfig 三个关键决策
- **CSRF 禁用**：CSRF 防护基于 Session+Cookie，JWT 在 Header 中传递，不受 CSRF 攻击影响
- **STATELESS**：不创建/不使用 Session，每个请求自带认证信息
- **BCrypt**：自动加盐，每次编码同一密码产生不同哈希，抵抗彩虹表攻击

### 4. GlobalExceptionHandler 处理链
```
请求异常
  ├── BusinessException → WARN 日志 + HTTP 200 + code!=200
  ├── MethodArgumentNotValidException → HTTP 400 + 字段错误
  ├── AccessDeniedException → HTTP 403
  ├── AuthenticationException → HTTP 401
  └── Exception → ERROR 日志 + HTTP 500（隐藏堆栈）
```

注意：Filter 层抛出的 Security 异常不会进入 @RestControllerAdvice，需要 AuthenticationEntryPoint / AccessDeniedHandler 处理。

### 5. 插件注册顺序
MybatisPlusInterceptor 内部按顺序执行：
1. PaginationInnerInterceptor（分页，必须最先）
2. OptimisticLockerInnerInterceptor（乐观锁）
3. 其他插件（租户、防全表更新等）

顺序错误会导致 SQL 改写异常。

## 面试题延伸

1. **为什么业务异常返回 HTTP 200？** → 前后端约定通过 code 判断，HTTP 状态码只表达传输层语义
2. **逻辑删除 vs 物理删除？** → 数据可恢复、关联查询不丢数据、审计追溯、合规要求
3. **BCrypt vs MD5/SHA256？** → BCrypt 自动加盐+计算成本高，抗暴力破解
4. **@RestControllerAdvice vs @ControllerAdvice？** → 前者自带 @ResponseBody
5. **乐观锁 vs 悲观锁？** → 乐观锁适合读多写少（版本号机制），悲观锁适合写多（SELECT FOR UPDATE）

## 练习

1. 给 SysUser 添加手机号唯一索引（考虑逻辑删除场景）
2. 在 GlobalExceptionHandler 中增加 `ConstraintViolationException` 处理（@Validated 在方法参数上的校验）
3. 用 H2 console 验证种子数据：启动应用后访问 `http://localhost:8080/h2-console`
4. 手动测试逻辑删除：deleteById 后用 H2 console 确认 is_deleted=1
