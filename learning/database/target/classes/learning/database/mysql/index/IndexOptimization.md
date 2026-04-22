# 索引优化实战：按角色查用户（分页）

对应 `learning/database/TARGET.md` 模块一「任务 2」。

## 1. 业务 SQL（初始易扫大量行）

```sql
SELECT u.*
FROM sys_user u
JOIN sys_user_role ur ON u.id = ur.user_id
JOIN sys_role r ON ur.role_id = r.id
WHERE r.role_name = 'admin' AND u.is_deleted = 0
ORDER BY u.created_at DESC
LIMIT 10 OFFSET 100;
```

## 2. EXPLAIN 关注点

| 字段 | 期望 |
|------|------|
| `type` | 避免对驱动表的 `ALL`；理想 `range`/`ref`/`eq_ref` |
| `key` | 实际使用的索引名 |
| `rows` | 扫描行数（越小越好，需结合实际基数） |
| `Extra` | `Using where` 常见；若能 `Using index` 覆盖则更优 |

**典型问题**：`sys_role` 上若无 `role_name` 索引，`WHERE r.role_name` 易全表扫描；`sys_user_role` 若无 `(role_id, user_id)`，从角色反查用户成本高。

## 3. 推荐索引（与 `rbac.sql` 对齐）

- `sys_role(role_name)`：**唯一** `uk_sys_role_name` — 等值命中 + 回表/连接成本低。
- `sys_user_role(role_id, user_id)`：**联合** `idx_sys_user_role_role_user` — 先锁角色，再取用户 id 列表。
- `sys_user(is_deleted, created_at)`：`idx_sys_user_deleted_created` — 过滤软删 + **排序字段**在同一索引前缀，利于 `ORDER BY u.created_at DESC`（是否完全避免 filesort 以实际 `EXPLAIN` 为准）。

## 4. 优化后对比方式

1. `schema/rbac.sql` 导入空库。  
2. 造数：`role` 少量、`user`/`user_role` 万级。  
3. 分别对「无二级索引版本」（可临时 `DROP INDEX` 对比）与「完整索引版本」执行 `EXPLAIN ANALYZE`（MySQL 8.0.18+）或 `EXPLAIN`。  
4. 记录 `rows`、`filtered`、`Extra` 与耗时。

## 5. TARGET 任务 3：三种场景索引思路（摘要）

| 场景 | 思路 |
|------|------|
| a. 按邮箱查用户 | `email` **唯一索引**（已在 `uk_sys_user_email`） |
| b. 状态 + 创建时间范围 | 低区分度列放联合索引左侧收益有限；常用 **`(created_at, status)`** 或 **`(status, created_at)`** 需用数据分布与查询模板验证；可配合**覆盖索引**减少回表 |
| c. 商品名全文 | **`FULLTEXT`** 索引或外部搜索（ES）；小数据可用 `LIKE 'prefix%'` + 普通索引 |
