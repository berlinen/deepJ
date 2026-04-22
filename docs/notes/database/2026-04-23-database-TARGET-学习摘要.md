# 阶段五 · 数据库深度 — 基于 TARGET 的一页总览

来源：`learning/database/TARGET.md`（验收以该文件为准）。  
关联：面试索引 `docs/interview/database/README.md` · 代码与脚本 `learning/database/` · 启动笔记 `2026-04-22-database-module-bootstrap.md`。

---

## 1. 阶段定位与周期

| 项 | 内容 |
|----|------|
| 定位 | MySQL（索引、事务、MVCC、锁）+ Redis（结构、持久化、缓存架构、分布式锁、集群） |
| 周期 | 约 4 周，每日约 4 小时 |
| 项目对齐 | `projects/rbac-system`（权限数据）、`projects/mall-system`（商品/订单） |

---

## 2. 总体目标（完成后应能）

- 解释 **B+ 树**与聚簇/二级索引，判断 SQL **是否走索引**及原因。  
- 使用 **EXPLAIN**（`type`/`key`/`rows`/`Extra`）给出**可落地的优化**（索引、改写、覆盖）。  
- 口述 **MVCC** 在 **RC vs RR** 下 ReadView 差异，能结合两 session 时间线判断可见性。  
- 设计 **Redis 缓存**（穿透/击穿/雪崩）与 **分布式锁** 方案，能说清权衡与坑。  
- 通过大厂 **数据库专项** 面试（本阶段 `docs/interview/database` 题为子集）。

---

## 3. 模块拆解（必须掌握 + 实战 + 面试）

### 模块一（约第 1–5 天）：MySQL 索引

**必须掌握**：B+ 树与叶子链表、聚簇 vs 非聚簇、回表与覆盖索引、联合索引与**最左前缀**、常见**索引失效**、`EXPLAIN` 核心字段。

**实战（TARGET）**

1. RBAC 完整 schema：`sys_user` / `sys_role` / `sys_permission` / `sys_user_role` / `sys_role_permission`，含软删、时间戳、注释与合理索引。  
2. 慢 SQL：按角色查用户分页 → `EXPLAIN` → 对比优化前后 **rows**。  
3. 三种场景索引方案：邮箱唯一、状态+时间范围、全文检索商品名。

**面试题（已落文档）**：`java-database-01-mysql-index.md`（B+ vs B、回表/覆盖、最左前缀与优化器重排、`SELECT *`、索引数量权衡）。

---

### 模块二（约第 6–9 天）：事务与锁

**必须掌握**：ACID 与 undo/redo/binlog、四种隔离级别与现象、**MVCC**（版本链、ReadView、RC/RR 快照差异）、行锁/间隙锁/临键、MDL、乐观 vs 悲观、两阶段提交与日志关系。

**实战（TARGET）**

1. 两 session **MVCC 可见性**实验 + 画 ReadView 判断流程（脚本：`mvcc_lab.sql`，入口：`MvccDemo`）。  
2. **间隙锁死锁**构造 + `SHOW ENGINE INNODB STATUS`（提示：`gap_lock_deadlock_hint.sql`）。  
3. **乐观锁扣库存** SQL + Java **重试**（`OptimisticStockUpdater`）。

**面试题**：`java-database-02-mysql-transaction-mvcc.md`（默认隔离级别与幻读、MVCC、三种日志、间隙锁、超卖与锁选型）。

---

### 模块三（约第 10–15 天）：Redis

**必须掌握**：各结构底层思路（SDS/listpack/quicklist 等）、常用命令与 TTL、RDB/AOF/混合、穿透/击穿/雪崩、`SET NX PX` 与 Redisson、事务与 `WATCH`、主从/哨兵/**Cluster 16384 槽**。

**实战（TARGET）**

1. RBAC **权限缓存**：Hash + TTL + 变更失效 + **布隆**防穿透（`PermissionCache` + `HashCache` / 内存替身）。  
2. **Redisson** 非阻塞锁防重复提交（`RedissonLockDemo`）。  
3. **ZSet 排行榜**：`ZINCRBY` / `ZREVRANGE … WITHSCORES`（`RankingService` + `SortedSetCache`）。

**面试题**：`java-database-03-redis.md`（快的原因、持久化、三大缓存问题、分布式锁与 Redlock、Cluster 分片）。

---

## 4. 自测 Checklist（摘自 TARGET）

- [ ] RBAC schema 与索引能讲清「为什么这样建」  
- [ ] 能用 EXPLAIN 指出 `type=ALL` 等问题并给出索引/改写方案  
- [ ] MVCC 实验做过，能画 ReadView 与可见性  
- [ ] 权限缓存、分布式锁、排行榜代码读过并改过参数或场景  
- [ ] 能闭卷回答 `docs/interview/database` 中各题

（与 rbac 项目集成、线上配置等可在后续迭代中打勾。）

---

## 5. 仓库内产出映射（便于找文件）

| TARGET 指向 | 仓库路径 |
|-------------|----------|
| RBAC DDL | `learning/database/src/main/resources/learning/database/mysql/schema/rbac.sql` |
| 索引优化说明 | `.../mysql/index/IndexOptimization.md` |
| MVCC / 死锁脚本 | `.../mysql/transaction/mvcc_lab.sql`、`gap_lock_deadlock_hint.sql` |
| MVCC 脚本读取 | `learning/database/.../mysql/transaction/MvccDemo.java` |
| 乐观锁扣减 | `.../OptimisticStockUpdater.java` |
| 权限缓存 | `learning/database/.../redis/cache/PermissionCache.java` 等 |
| 分布式锁 | `.../redis/lock/RedissonLockDemo.java` |
| 排行榜 | `.../redis/leaderboard/RankingService.java` 等 |

---

## 6. 建议学习顺序（每日）

1. 读 TARGET 当前小节「必须掌握」→ 对照面试 md 自测能否口述。  
2. 做「实战任务」：SQL 在 MySQL 跑通，Java 在模块内 `mvn test` 与本地 Redis（可选）验证。  
3. 在 `docs/notes/database/` 追加一篇当日笔记：`yyyy-mm-dd-主题.md`（命令、EXPLAIN 截图要点、结论一句）。  
4. 周末：过一遍 Checklist，补弱项链接回 TARGET 条目。
