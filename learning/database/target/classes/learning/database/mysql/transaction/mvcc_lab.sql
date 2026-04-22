-- MVCC 可见性实验脚本（TARGET 模块二 · 任务 1）
-- 用法：开两个 session（S1 / S2），按步骤顺序执行；隔离级别默认 RR 时可观察快照读差异。
-- 请先：CREATE DATABASE lab; USE lab; 并准备一张简单表（示例见下）。

SET SESSION transaction_isolation = 'REPEATABLE-READ';

DROP TABLE IF EXISTS mvcc_wallet;
CREATE TABLE mvcc_wallet (
    id INT PRIMARY KEY,
    balance INT NOT NULL
) ENGINE=InnoDB;

INSERT INTO mvcc_wallet (id, balance) VALUES (1, 100);

-- ---------------------------------------------------------------------------
-- 时间线（文字说明，执行时自行在两侧交替执行）
-- ---------------------------------------------------------------------------
-- T1  S1: BEGIN;
-- T2  S1: SELECT balance FROM mvcc_wallet WHERE id=1;        -- 记结果 A
-- T3  S2: BEGIN;
-- T4  S2: UPDATE mvcc_wallet SET balance=200 WHERE id=1;
-- T5  S2: COMMIT;
-- T6  S1: SELECT balance FROM mvcc_wallet WHERE id=1;        -- RR 下通常仍为 A；RC 下多为 200
-- T7  S1: COMMIT;

-- 当前读对比（可选）：
-- S1 在 T6 使用：SELECT balance FROM mvcc_wallet WHERE id=1 FOR UPDATE;
-- 观察与快照读的差异。
