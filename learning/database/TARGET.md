# 阶段五：数据库深度 — 学习目标与计划

> **定位**：MySQL + Redis 是后端工程师的命脉。不懂索引原理、不懂事务隔离、不懂缓存击穿，面试必败。
> **预计周期**：4 周（每日 4 小时）
> **对应项目**：projects/rbac-system（权限数据存储）、projects/mall-system（商品/订单）

---

## 总体目标

完成本阶段后，你必须能做到：
- 解释 B+ 树索引结构，分析一条 SQL 是否走索引及原因
- 用 EXPLAIN 分析执行计划，给出优化方案
- 手写 MVCC 读已提交和可重复读的数据可见性逻辑
- 设计 Redis 缓存方案，解决缓存穿透/击穿/雪崩
- 通过大厂数据库专项面试题

---

## 模块一：MySQL 索引原理（第 1-5 天）

### 必须掌握
- **B+ 树结构**：
  - 叶子节点存完整数据（聚簇索引）或主键（非聚簇索引）
  - 叶子节点双向链表，支持范围查询
  - 树高通常 3 层，支撑千万级数据
- **聚簇索引 vs 非聚簇索引**：
  - InnoDB 主键即聚簇索引
  - 二级索引叶子节点存主键值 → 回表查询
  - 覆盖索引：二级索引包含查询所有字段，无需回表
- **索引类型**：主键索引、唯一索引、普通索引、联合索引、全文索引
- **联合索引最左前缀原则**：`(a, b, c)` 支持 `a`、`a+b`、`a+b+c`，不支持 `b`、`c`
- **索引失效场景**（必须全部掌握）：
  - 最左前缀违反
  - 列上有函数/运算：`WHERE YEAR(create_time) = 2024`
  - 隐式类型转换：`WHERE user_id = '123'`（字符串转数字）
  - `LIKE '%xxx'` 前缀模糊
  - `OR` 连接非索引列
  - `!=`、`NOT IN`、`NOT EXISTS`
- **EXPLAIN 字段解读**：`type`（ALL/index/range/ref/eq_ref/const）、`key`、`rows`、`Extra`

### 实战任务
```sql
-- 任务 1：为 RBAC 系统设计完整的数据库 schema
-- 表：sys_user, sys_role, sys_permission, sys_user_role, sys_role_permission
-- 要求：
--   - 合理的索引设计（联合索引、覆盖索引）
--   - 软删除字段 is_deleted + deleted_at
--   - 自动更新时间戳：created_at, updated_at
--   - 添加适当注释

-- 任务 2：索引优化实战（慢查询分析）
-- 场景：查询某角色下的所有用户（带分页）
-- 初始 SQL（全表扫描）：
SELECT u.* FROM sys_user u
  JOIN sys_user_role ur ON u.id = ur.user_id
  JOIN sys_role r ON ur.role_id = r.id
WHERE r.role_name = 'admin' AND u.is_deleted = 0
ORDER BY u.created_at DESC LIMIT 10 OFFSET 100;
-- 用 EXPLAIN 分析，设计索引方案，对比优化前后 rows 扫描数

-- 任务 3：写出以下每种场景的最优索引方案并说明原因
-- a. 按邮箱查用户（唯一查询）
-- b. 按状态+创建时间范围查订单（状态区分度低）
-- c. 全文搜索商品名称
```

### 面试题
1. B+ 树和 B 树的区别？为什么数据库选择 B+ 树？
2. 什么是回表？什么是覆盖索引？如何避免回表？
3. 联合索引的最左前缀原则是什么？`(a, b, c)` 索引，`WHERE b=1 AND a=2` 能走索引吗？
4. 为什么 `SELECT *` 比 `SELECT 具体字段` 慢？
5. 一张表最多能建多少索引？索引越多越好吗？

---

## 模块二：MySQL 事务与锁（第 6-9 天）

### 必须掌握
- **四大事务特性 ACID**：原子性（undo log）、一致性、隔离性（MVCC）、持久性（redo log）
- **四种隔离级别**：
  - `READ UNCOMMITTED`：脏读
  - `READ COMMITTED`：不可重复读，Oracle/SQL Server 默认
  - `REPEATABLE READ`：幻读（InnoDB 默认，间隙锁解决幻读）
  - `SERIALIZABLE`：最高，性能最差
- **MVCC 原理**（可重复读下）：
  - 每行数据有 `trx_id`（事务 ID）和 `roll_pointer`（回滚指针）
  - ReadView：`m_ids`（活跃事务列表）、`min_trx_id`、`max_trx_id`、`creator_trx_id`
  - 可见性规则：`trx_id < min_trx_id` 可见，`trx_id > max_trx_id` 不可见
  - RC 每次快照读创建新 ReadView，RR 只在第一次创建
- **锁机制**：
  - 行锁：记录锁（Record Lock）、间隙锁（Gap Lock）、临键锁（Next-Key Lock）
  - 表锁：MDL（元数据锁）、意向锁
  - 乐观锁：版本号 CAS 更新，适合读多写少
  - 悲观锁：`SELECT ... FOR UPDATE`，适合写多
- **redo log vs undo log vs binlog**：
  - redo log：InnoDB 物理日志，崩溃恢复（WAL）
  - undo log：逻辑日志，事务回滚 + MVCC
  - binlog：Server 层逻辑日志，主从复制

### 实战任务
```sql
-- 任务 1：MVCC 可见性验证实验
-- 开两个 session，按时间线执行操作，判断每个 SELECT 的结果
-- 画出 ReadView 创建时机和可见性判断过程

-- 任务 2：间隙锁死锁实验
-- 构造两个事务相互等待间隙锁的场景
-- 用 SHOW ENGINE INNODB STATUS 分析死锁日志

-- 任务 3：用乐观锁实现库存扣减（防超卖）
UPDATE product SET stock = stock - #{quantity}, version = version + 1
WHERE id = #{id} AND version = #{version} AND stock >= #{quantity}
-- 写 Java 代码调用，包含重试逻辑
```

### 面试题
1. MySQL 默认隔离级别是什么？如何解决幻读？
2. MVCC 的原理是什么？RC 和 RR 下 MVCC 有什么区别？
3. redo log、undo log、binlog 分别是什么？有什么区别？
4. 什么是间隙锁？什么情况下会产生间隙锁？
5. 如何解决超卖问题？乐观锁和悲观锁各有什么优缺点？

---

## 模块三：Redis 核心（第 10-15 天）

### 必须掌握
- **数据结构与底层实现**：
  - String：SDS（简单动态字符串）
  - Hash：listpack（小）→ hashtable（大）
  - List：listpack（小）→ quicklist（大）
  - Set：listpack（小）→ hashtable（大）
  - ZSet：listpack（小）→ skiplist + hashtable（大）
- **核心命令**：每种数据结构的增删改查 + 过期 TTL
- **持久化**：
  - RDB：定时快照，文件小，恢复快，丢数据
  - AOF：记录写命令，`everysec` 策略，丢 1 秒数据
  - RDB + AOF 混合（推荐生产）
- **缓存三大问题**（必须能解决）：
  - 缓存穿透：查不存在的 key → 布隆过滤器 / 空值缓存
  - 缓存击穿：热点 key 过期 → 互斥锁 / 逻辑过期
  - 缓存雪崩：大量 key 同时过期 → 随机 TTL / 永不过期
- **分布式锁**：`SET key value NX PX timeout`，Redisson 看门狗机制
- **Redis 事务**：`MULTI/EXEC`，乐观锁 `WATCH`
- **Redis 集群**：主从复制、哨兵模式、Cluster 分片（16384 槽）

### 实战任务
```java
// 任务 1：用 Redis 实现 RBAC 权限缓存
// 用户登录后，将权限列表缓存到 Redis Hash
// Key: "user:perm:{userId}"，TTL: 30 分钟
// 权限变更时主动删除缓存（Cache-Aside 模式）
// 布隆过滤器预防缓存穿透（不存在的用户 ID）

// 任务 2：用 Redisson 实现分布式锁
// 场景：防止用户重复提交（表单防重）
// Key: "lock:submit:{userId}:{formType}"，TTL: 5 秒
// 用 tryLock(0, 5, TimeUnit.SECONDS) 实现非阻塞获取

// 任务 3：用 Redis ZSet 实现排行榜
// 商品月销量排行榜：ZADD sales 100 "product:1"
// Top 10 商品：ZREVRANGE sales 0 9 WITHSCORES
// 实时更新分数：ZINCRBY sales 1 "product:1"
```

### 面试题
1. Redis 为什么这么快？单线程如何处理高并发？
2. Redis 的持久化方式有哪些？生产环境如何配置？
3. 如何解决缓存穿透、缓存击穿、缓存雪崩？
4. 分布式锁用 Redis 如何实现？有什么问题？Redlock 算法是什么？
5. Redis Cluster 的数据分片原理是什么？

---

## 完成标准（自测 Checklist）

- [ ] RBAC 系统完整 schema 设计完成，所有表有合理索引
- [ ] 能用 EXPLAIN 分析 SQL，指出 type=ALL 的问题并优化
- [ ] MVCC 可见性实验完成，能画出 ReadView 判断流程
- [ ] Redis 权限缓存已集成到 rbac-system 项目
- [ ] 分布式锁实现并有单元测试
- [ ] 能不看资料回答本阶段所有面试题

---

## 预期产出文件

```
src/main/java/learning/database/
├── mysql/transaction/
│   ├── MvccDemo.java
│   └── OptimisticStockUpdater.java            # 乐观锁扣库存 + 重试（模块二任务 3）
└── redis/
    ├── cache/
    │   ├── HashCache.java
    │   ├── InMemoryHashCache.java
    │   └── PermissionCache.java
    ├── lock/RedissonLockDemo.java
    └── leaderboard/
        ├── SortedSetCache.java
        ├── InMemorySortedSetCache.java
        └── RankingService.java

src/main/resources/learning/database/mysql/
├── schema/rbac.sql
├── index/IndexOptimization.md
└── transaction/
    ├── mvcc_lab.sql
    └── gap_lock_deadlock_hint.sql
```

说明：SQL 与 Markdown 放在 `resources` 便于随 classpath 读取与版本管理；`rbac.sql` 亦可在 MySQL 客户端直接 `SOURCE`。
