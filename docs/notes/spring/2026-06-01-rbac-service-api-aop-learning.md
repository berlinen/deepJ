# RBAC 项目 · 第 5 步：Service 层 + RESTful API + AOP 操作日志

> 日期：2026-06-01
> 项目：`projects/rbac-system`
> 范围：DTO（6个）、Service（4个）、Controller（2个）、AOP（2个）

---

## 一、四层数据流

```
Controller（DTO 入/VO 出）→ Service（业务+事务）→ Mapper（SQL）→ Entity（表）
```

### 数据对象分层
| 对象 | 方向 | 作用 |
|------|------|------|
| DTO（Request） | 前端→后端 | 接收请求 + 校验注解 |
| Entity | 数据库↔后端 | 表映射（含 password 等敏感字段） |
| VO（View Object） | 后端→前端 | 只暴露安全字段 |

**VO vs @JsonIgnore**：VO 从架构上杜绝泄露（类里没 password 字段），@JsonIgnore 只是隐藏。

---

## 二、DTO 层

### PageQuery — 分页统一封装
- `page`（默认 1）、`size`（默认 20，@Max 100 防 OOM）、`keyword`（可选搜索词）

### 创建 vs 更新 DTO 分离
- **CreateRequest**：username/password 必填（@NotBlank）
- **UpdateRequest**：所有字段可选，null = 不更新（局部更新）

### 参数校验注解
| 注解 | 作用 |
|------|------|
| @NotBlank | 非 null + 非空串 |
| @Size(min,max) | 长度范围 |
| @Email | 邮箱格式 |
| @Pattern(regexp) | 正则匹配 |
| @Min/@Max | 数值范围 |

### @Valid vs @Validated
- @Valid（JSR-303）：标准校验，不支持分组 → 大多数场景够用
- @Validated（Spring）：支持分组校验（创建/更新用不同规则）

---

## 三、Service 层

### UserService 核心方法

| 方法 | 事务 | 关键设计 |
|------|------|---------|
| listUsers | readOnly | 分页 + LambdaQueryWrapper 模糊搜索 |
| createUser | rollbackFor | 用户名唯一校验 + BCrypt 加密 |
| updateUser | rollbackFor | 局部更新（MP 默认忽略 null） |
| deleteUser | rollbackFor | 逻辑删除 + 清权限缓存 |
| assignRoles | rollbackFor | 先删旧关联 + 批量插新 + 清缓存 |

### @Transactional 要点（⭐面试高频）
- `rollbackFor = Exception.class`：受检异常也回滚 → 写操作推荐加
- `readOnly = true`：只读事务，可优化性能 + 路由从库
- **事务不生效 3 坑**：同类内部调用、方法非 public、异常被 catch 吞掉

### RoleService 删除级联
```
deleteRole(id):
  1. 逻辑删除角色（@TableLogic → UPDATE is_deleted=1）
  2. 物理删角色-权限关联
  3. 物理删用户-角色关联
  4. 清所有用户权限缓存
  5. 刷新 URL→权限映射
```

**为什么不用数据库外键？** → 性能差（锁表范围大），难以做业务逻辑。互联网公司在应用层实现。

### PermissionCacheService — Cache Aside 模式
```
读: Redis → miss → DB → 写 Redis（TTL 30min）
写: 更新 DB → refreshCache() → 重新加载到 Redis
```

### UserPermissionService — 用户权限缓存
- Key: `rbac:user_perms:{userId}`
- TTL: 30min（空集合 5min 防穿透）
- 清除时机：角色变更 → 清该用户；角色权限变更 → 清所有用户

---

## 四、Controller 层 — RESTful API

### 接口总览
| 路径 | 方法 | 操作 | @OperationLog |
|------|------|------|--------------|
| /api/v1/users | GET | 分页查 | ❌ |
| /api/v1/users/{id} | GET | 详情 | ❌ |
| /api/v1/users | POST | 创建 | ✅ |
| /api/v1/users/{id} | PUT | 更新 | ✅ |
| /api/v1/users/{id} | DELETE | 删除 | ✅ |
| /api/v1/users/{id}/roles | PUT | 分配角色 | ✅ |
| /api/v1/roles/{id}/permissions | PUT | 分配权限 | ✅ |

### RESTful 设计原则
- 名词复数：/users、/roles
- HTTP 方法区分操作
- 嵌套资源：/roles/{id}/permissions
- URL 路径版本号：/api/v1/...

### 动态权限 vs @PreAuthorize
- 本项目用动态权限（DynamicAuthorizationManager），配置在数据库
- @PreAuthorize 需要权限编码在 JWT 中 → Token 大 + 权限变更不即时

---

## 五、AOP 操作日志

### @OperationLog 注解
- `@Target(METHOD)` + `@Retention(RUNTIME)`（AOP 必须运行时保留）
- 属性：`module`（"用户管理"）+ `action`（"创建用户"）

### OperationLogAspect — @Around 环绕通知
```
1. 记录 startTime
2. pjp.proceed() → 执行目标方法
3. catch 异常 → 记录 error → 重新 throw
4. finally → saveLog(无论成功/失败都记)
```

### 设计原则
- **不影响主流程**：saveLog 整体 try-catch，DB 挂了业务也不受影响
- **异常透传**：catch 后 throw，绝不吞业务异常
- **参数脱敏**：生产环境需脱敏 password 等敏感字段

### AOP 术语
| 术语 | 本项目 |
|------|--------|
| Aspect | OperationLogAspect |
| Pointcut | @annotation(operationLog) |
| Advice | @Around |
| Weaving | CGLIB 动态代理 |

### @Around vs @AfterReturning vs @AfterThrowing
- @Around：前后都能控制（最强大，适合计时+结果+异常）
- @AfterReturning：只在正常返回后
- @AfterThrowing：只在异常后

### Spring AOP 两种代理
- JDK 动态代理：目标类有接口 → InvocationHandler
- CGLIB：目标类无接口 → 生成子类
- Spring Boot 默认 CGLIB

---

## 六、面试高频题清单

1. **Entity、DTO、VO 的区别？为什么不直接返回 Entity？**
2. **@Transactional 什么时候不生效？列举 3 个坑。**
3. **创建和更新为什么要分两个 DTO？**
4. **PUT vs PATCH 区别？企业项目通常怎么做？**
5. **先删后插 vs diff 增量更新？什么场景用哪个？**
6. **为什么不用数据库外键做级联删除？**
7. **Cache Aside 的读写流程？先更新 DB 还是先删缓存？**
8. **缓存穿透/击穿/雪崩的区别和解决方案？**
9. **@Retention 三种级别的区别？AOP 必须用哪个？**
10. **Spring AOP 两种代理方式？默认用哪个？**
