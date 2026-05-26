# MyBatis-Plus · 模块六（面试）

来源：`learning/spring/TARGET.md` 模块六。

> **RBAC 项目关联**：整个 RBAC 项目的数据层就是 MP 的落地。
> - `BaseMapper<SysUser>` 等继承 → 单表 CRUD 零 SQL（面试题 1）
> - `LambdaQueryWrapper<SysUser>.eq(SysUser::getUsername, "admin")` → 类型安全查询
> - `@TableLogic` + `isDeleted` 字段 → 逻辑删除（面试题 4）
> - `@Version` + `OptimisticLockerInnerInterceptor` → 乐观锁（面试题 5）
> - `MetaObjectHandler` + `@TableField(fill)` → 审计字段自动填充（面试题 6）
> - `PaginationInnerInterceptor(DbType.H2)` → 分页
> - `UserMapper.selectRoleCodesByUserId` → @Select 多表联查

---

## 1. MyBatis 和 MyBatis-Plus 的区别？

**30 秒版：** MyBatis-Plus 是 MyBatis 的增强工具，只做加法不做减法。单表 CRUD、分页、条件构造器、代码生成、插件体系都是 MP 加的；复杂多表关联仍然回到 XML 或 `@Select` 手写 SQL。

**深挖版：**

| 维度 | MyBatis | MyBatis-Plus |
|------|---------|-------------|
| 单表 CRUD | 手写 XML/注解 | `BaseMapper` 零代码 |
| 条件查询 | 手写 WHERE | `LambdaQueryWrapper` 类型安全 |
| 分页 | 手写 LIMIT 或 PageHelper | `PaginationInnerInterceptor` |
| 逻辑删除 | 手写 `is_deleted` 条件 | `@TableLogic` 自动改写 |
| 乐观锁 | 手写 `version` 条件 | `@Version` + `OptimisticLockerInnerInterceptor` |
| 自动填充 | 无 | `MetaObjectHandler` |
| 代码生成 | 无 | Generator 自动生成 Entity/Mapper/Service |

**项目结合：** RBAC 系统中用户、角色、权限三张单表用 MP 的 `BaseMapper` + `LambdaQueryWrapper`；用户-角色多表关联查询用 `@Select` 写在 `UserMapper` 中。

**追问预案：**
- MP 的 `ServiceImpl.saveBatch()` 默认每 1000 条 `flushStatements()`，为什么？→ MyBatis 的 `BATCH` 执行器攒 SQL 到一定量后一次性发给数据库，减少网络往返。
- `LambdaQueryWrapper` 相比 `QueryWrapper`？→ 用方法引用（`SysUser::getUsername`）代替字符串，编译期发现字段名错误。
- **项目代码对照**：看 `RbacInfrastructureIntegrationTest.insertAndSelect()` → 验证 `userMapper.insert(user)` 后 `user.getId()` 被回填

---

## 2. `#{}` 和 `${}` 的区别？为什么 `${}` 有注入风险？

**30 秒版：** `#{}` 是预编译占位符，值通过 `PreparedStatement` 参数绑定传入，不会拼入 SQL 文本；`${}` 是字符串替换，值直接拼进 SQL 语句，如果包含用户输入就会产生 SQL 注入。

**深挖版：**

```sql
-- #{}：生成 SELECT * FROM sys_user WHERE username = ?
-- 参数通过 JDBC PreparedStatement.setString() 传入，数据库引擎负责转义

-- ${}：生成 SELECT * FROM sys_user WHERE username = 'alice'
-- 值直接拼进 SQL 文本，如果输入是 "' OR 1=1 --" 就会注入
```

**唯一合理使用 `${}` 的场景：**
- 动态表名、列名（如分库分表 `order_${month}`）
- `ORDER BY ${column}` 动态排序字段
- 这些位置不能用占位符，因为 SQL 语法要求标识符而非值

**安全做法：** 即使用 `${}`，也必须在 Java 层做白名单校验，不能直接传用户输入。

---

## 3. MyBatis 一级缓存/二级缓存是什么？有什么问题？

**30 秒版：**
- 一级缓存：`SqlSession` 级别，默认开启，同一个 Session 内相同查询只查一次数据库。
- 二级缓存：`Mapper` 级别，需显式开启，跨 Session 共享查询结果。

**深挖版：**

| 缓存 | 作用域 | 默认 | 失效场景 |
|------|--------|------|---------|
| 一级 | SqlSession | 开 | Session 关闭/提交/执行了 update/insert/delete |
| 二级 | Mapper (namespace) | 关 | 该 namespace 下任何写操作 |

**一级缓存的坑：**
- Spring 默认每个方法一个新 SqlSession（`SqlSessionTemplate` 代理），所以同一个 Service 方法内两次相同查询会命中一级缓存。
- 但如果两个 Service 方法（不同事务）分别查询，一级缓存不共享。

**二级缓存的坑：**
- 多表关联查询时，A 表更新不会让 B 表的二级缓存失效 → 脏读。
- 分布式部署下，各节点二级缓存不共享 → 不一致。
- 所以生产环境通常**不开**二级缓存，改用 Redis 做显式缓存。

**项目结合：** RBAC 系统不依赖 MP 二级缓存。权限数据变化频繁，用 Redis 缓存权限树，修改权限时主动清除缓存。

---

## 4. MP 的逻辑删除怎么实现？为什么能"自动过滤"？

**30 秒版：** `@TableLogic` 标注的字段，MP 在生成 SQL 时自动改写：`DELETE` → `UPDATE SET is_deleted=1`，`SELECT` → 追加 `WHERE is_deleted=0`。

**深挖版：**

改写发生在 `MybatisDefaultParameterHandler` 和 SQL 构造阶段，不是运行期 AOP 代理。具体流程：

1. `LogicalDeleteInnerInterceptor`（或 `LogicSqlInjector`）检查 entity 是否有 `@TableLogic` 字段。
2. 对 `deleteById`：把 `DELETE FROM table WHERE id=?` 改写成 `UPDATE table SET is_deleted=1 WHERE id=? AND is_deleted=0`。
3. 对 `selectById`/`selectList`：在 WHERE 后追加 `AND is_deleted=0`。
4. 对 `updateById`：在 WHERE 后追加 `AND is_deleted=0`（已删除的行不能更新）。

**绕过方式：** 用 `@Select("SELECT * FROM table WHERE id=#{id}")` 手写 SQL，MP 不会改写。

**企业注意：**
- 唯一索引要加 `is_deleted`：否则同用户名删除后再注册会冲突。
- 外键约束不认逻辑删除：关联表需要自己也做逻辑删除过滤。
- 大表定期物理归档：逻辑删除只是标记，数据仍占空间。

---

## 5. MyBatis-Plus 的乐观锁怎么实现？和悲观锁什么区别？

**30 秒版：** `@Version` 字段 + `OptimisticLockerInnerInterceptor`。更新时 SQL 自动追加 `WHERE version=old`，entity 的 version 原地递增。如果影响行数为 0 说明并发冲突，`updateById` 返回 `false`。

**深挖版：**

```sql
-- 原始 entity version=0，调用 updateById(user) 后：
-- SQL: UPDATE sys_user SET ..., version=1 WHERE id=1 AND version=0
-- entity.version 被拦截器原地改为 1
-- 如果 DB 里 version 已经不是 0（被别人改过），0 rows affected → return false
```

| 对比 | 乐观锁 | 悲观锁 |
|------|--------|--------|
| 原理 | 版本号比对 | `SELECT ... FOR UPDATE` 行级锁 |
| 适用 | 冲突概率低（用户资料修改） | 冲突概率高（库存扣减、余额变动） |
| 性能 | 不持锁，并发好 | 持锁，可能死锁 |
| 失败处理 | 重试或报错 | 等待或超时 |

**追问预案：**
- 乐观锁重试怎么做？→ AOP 切面 + `@Retryable`，或者业务层 while 循环。
- `@Version` 支持 `int`/`Integer`/`long`/`Long`/`Date`/`Timestamp`。

---

## 6. MetaObjectHandler 自动填充的原理？

**30 秒版：** `MetaObjectHandler` 在 MyBatis 执行 insert/update 前回调，通过 `MetaObject` 反射设置字段值。配合 `@TableField(fill = FieldFill.INSERT)` 使用。

**深挖版：**

- `strictInsertFill` / `strictUpdateFill`：只在字段为 null 时填充，已有值不覆盖。
- `setFieldValByName`：无条件覆盖（慎用）。
- 审计字段（`createdBy`/`updatedBy`）从 `SecurityContextHolder` 取当前登录人；无登录态时回退为 `"system"`。
- **不要在 `updateFill` 里碰 `version` 字段**：它由 `OptimisticLockerInnerInterceptor` 管理，手动设置会冲突。

> **项目代码对照**：
> - `BaseEntity.java`：看 `@TableField(fill=FieldFill.INSERT)` 和 `@Version`、`@TableLogic` 注解
> - `AuditingMetaObjectHandler.java`：看 `strictInsertFill` / `strictUpdateFill` 的实际调用
> - `MybatisPlusConfig.java`：看插件注册顺序（分页 → 乐观锁）
> - `RbacInfrastructureIntegrationTest.logicalDelete()`：看 deleteById 后 selectById 返回 null 的验证

---

## 7. 追问方向

- **MP 的 SQL 注入防护**：所有 BaseMapper 方法用 `#{}` 预编译，安全。但手写 `@Select` 时自己负责
- **MP 与 JPA 的对比**：JPA 更面向对象（实体关系映射），MP 更面向 SQL（灵活可控）。企业选型看团队偏好
- **MP 的代码生成器**：AutoGenerator 可一键生成 Entity/Mapper/Service/Controller，但生产代码不建议直接用模板，应按业务定制
- **MP 的 TenantLineInnerInterceptor**：多租户 SQL 自动追加 `WHERE tenant_id=X`，SaaS 项目必用
- **MP 3.5.x 新特性**：`MybatisPlusInterceptor` 替代旧版 `PaginationInterceptor`，插件体系更统一
