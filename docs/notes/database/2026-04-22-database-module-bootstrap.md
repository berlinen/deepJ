# 数据库阶段启动笔记（2026-04-22）

对照：`learning/database/TARGET.md`。

---

## 1. 阶段目标（四周 · 约每日 4h）

- MySQL：索引与 **EXPLAIN**、慢 SQL 优化、事务与 **MVCC**、锁与死锁、乐观扣库存。
- Redis：结构命令、持久化、穿透/击穿/雪崩、分布式锁、ZSet 排行榜与集群概念。
- 产出与 rbac 项目、商城等实战对齐（见 TARGET「对应项目」）。

---

## 2. 模块与学习顺序

| 约第几天 | 模块 | 产出 |
|----------|------|------|
| 1–5 | MySQL 索引 | `rbac.sql`、`IndexOptimization.md`、面试 `java-database-01-*` |
| 6–9 | 事务与锁 | `mvcc_lab.sql`、`MvccDemo` / 乐观锁 Java、面试 `java-database-02-*` |
| 10–15 | Redis | `PermissionCache`、`RedissonLockDemo`、`RankingService`、面试 `java-database-03-*` |

---

## 3. 本地建议命令

- MySQL：导入 `learning/database/src/main/resources/learning/database/mysql/schema/rbac.sql` 后执行 `EXPLAIN` 与慢 SQL 对比。
- Redis：本机或 Docker 起 Redis，再跑 `RedissonLockDemo` / `PermissionCache` 集成（单元测试侧已用内存/ Mock 保证 CI 可过）。

---

## 4. 自测 Checklist（摘自 TARGET）

- [ ] RBAC schema 与索引设计能讲清理由
- [ ] 能用 EXPLAIN 指出 `type=ALL` 并给出索引方案
- [ ] MVCC 两 session 时间线 + ReadView 能画
- [ ] 权限缓存、分布式锁、排行榜代码读过并改过一处参数
- [ ] 能闭卷回答 `docs/interview/database` 中的面试题
