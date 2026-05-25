# MyBatis-Plus 持久层效率提升

## 需求背景

企业系统的数据访问层有大量重复代码：单表 CRUD、分页查询、逻辑删除、审计字段填充、乐观锁并发控制。如果每条都手写 SQL 或 XML，效率低且容易遗漏统一规则。MyBatis-Plus 在 MyBatis 之上提供通用 CRUD、条件构造器、插件体系，把 80% 的样板代码变成框架行为。

## 架构思路

- `BaseEntity`：抽取审计字段（`createdAt`/`updatedAt`/`createdBy`/`updatedBy`）、乐观锁（`@Version`）、逻辑删除（`@TableLogic`），所有实体继承它。
- `SysUserMapper extends BaseMapper<SysUser>`：单表零 SQL；复杂关联用 `@Select` 或 XML 补充。
- `SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser>`：获得 `save`/`removeById`/`getOne`/`page`/`lambdaQuery` 等链式 API。
- `AuditingMetaObjectHandler`：`MetaObjectHandler` 在 insert/update 时自动填充审计字段，从 `SecurityContextHolder` 取当前操作人。
- `SlowSqlInterceptor`：自定义 MyBatis `Interceptor`，统计每条 SQL 执行时间，超过阈值记告警日志。
- `MybatisPlusConfig`：注册 `PaginationInnerInterceptor`（物理分页）和 `OptimisticLockerInnerInterceptor`（乐观锁）。

## 代码路径

| 文件 | 说明 |
|------|------|
| `learning/spring/src/main/java/learning/spring/mybatis/entity/BaseEntity.java` | 公共基类 |
| `learning/spring/src/main/java/learning/spring/mybatis/entity/SysUser.java` | 业务实体 |
| `learning/spring/src/main/java/learning/spring/mybatis/mapper/SysUserMapper.java` | BaseMapper + 自定义 `@Select` |
| `learning/spring/src/main/java/learning/spring/mybatis/service/SysUserServiceImpl.java` | ServiceImpl + LambdaQueryWrapper |
| `learning/spring/src/main/java/learning/spring/mybatis/handler/AuditingMetaObjectHandler.java` | 审计自动填充 |
| `learning/spring/src/main/java/learning/spring/mybatis/interceptor/SlowSqlInterceptor.java` | 慢 SQL 监控 |
| `learning/spring/src/main/java/learning/spring/mybatis/config/MybatisPlusConfig.java` | 插件注册 |
| `learning/spring/src/test/java/learning/spring/mybatis/MybatisPlusLearningTest.java` | 16 项集成测试 |

## 原理解释

### @TableLogic 逻辑删除

`@TableLogic` 不是运行期 AOP，而是 SQL 构造期改写。MP 生成 `deleteById` 时把 `DELETE` 改成 `UPDATE SET is_deleted=1`；生成 `selectById` / `selectList` 时自动追加 `WHERE is_deleted=0`。如果想绕过过滤（运维/统计场景），用 `@Select` 手写 SQL 即可。

### @Version 乐观锁

`OptimisticLockerInnerInterceptor` 在 `updateById` 执行前：
1. 反射找到 `@Version` 字段，读取当前值（oldVersion）。
2. 把 entity 的 version 原地设为 `oldVersion + 1`。
3. 改写 SQL：`UPDATE ... SET ..., version=1 WHERE id=? AND version=0`。
4. 如果返回影响行数为 0，说明并发冲突，`updateById` 返回 `false`。

### 插件顺序

`MybatisPlusInterceptor` 的 inner 拦截器按注册顺序执行：
1. `PaginationInnerInterceptor` — 必须最先，因为它要改写 LIMIT/OFFSET，后续拦截器在改写后的 SQL 上继续处理。
2. `OptimisticLockerInnerInterceptor` — 在分页 SQL 基础上追加 version 条件。
3. 自定义 `SlowSqlInterceptor` — 作为独立 MyBatis plugin，在最外层统计执行时间。

### MetaObjectHandler 自动填充

`strictInsertFill` / `strictUpdateFill` 只填充 **null** 字段，已有值不覆盖。`updateFill` 里不要手动碰 `version`，它由乐观锁拦截器管理。

## 企业实践

- **分页必须物理分页**：`PaginationInnerInterceptor` 生成 `LIMIT ? OFFSET ?`，不要查全表再在内存翻页。`DbType` 要与实际数据库匹配（H2/MySQL/PostgreSQL）。
- **逻辑删除不是万能**：关联查询、唯一索引、外键约束都要额外处理 `is_deleted`；大数据量归档通常还是物理删除 + 归档表。
- **审计字段从 SecurityContext 取**：`AuditingMetaObjectHandler` 在系统任务（无登录态）时回退为 `"system"`，不要直接抛异常。
- **慢 SQL 阈值 500ms~1s**：生产环境通常接入 Prometheus + Grafana，而不是只打日志。`SlowSqlInterceptor` 的 `recentEntries` 可对接 Micrometer metrics。
- **乐观锁适合低冲突**：高并发秒杀/库存扣减场景冲突率太高，应改为悲观锁（`SELECT ... FOR UPDATE`）或 Redis 分布式锁。

## 面试追问

1. `LambdaQueryWrapper` 相比 `QueryWrapper` 有什么优势？（编译期类型安全，字段改名时 IDE 能报错）
2. `ServiceImpl.saveBatch()` 的底层原理是什么？为什么默认每 1000 条刷一次？
3. `@TableField(fill = FieldFill.INSERT_UPDATE)` 和 `FieldFill.INSERT` 的区别？
4. 乐观锁和悲观锁在什么场景下分别使用？
5. MyBatis 一级缓存在什么情况下会失效？`SqlSession` 关闭后呢？

## 练习

1. 给 `SysUser` 增加 `@TableField(exist = false)` 的 `roleNames` 字段，用 XML 实现用户-角色关联查询。
2. 把 `SlowSqlInterceptor` 对接 `io.micrometer.core.instrument.Timer`，统计 p99 耗时。
3. 在 `projects/rbac-system` 接入 MyBatis-Plus：建表、实体生成、分页查询、逻辑删除、审计填充，全部跑通。
