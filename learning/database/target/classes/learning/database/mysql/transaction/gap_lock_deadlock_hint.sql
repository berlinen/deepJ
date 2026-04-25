-- 间隙锁 / 死锁实验提示（TARGET 模块二 · 任务 2）
-- 思路：两事务按不同顺序锁定相邻间隙或记录，形成循环等待。
-- 分析：SHOW ENGINE INNODB STATUS\G 查看 LATEST DETECTED DEADLOCK。

-- 示例骨架（需按实际索引与数据调整 id 范围）：
-- Session A: BEGIN; SELECT * FROM mvcc_wallet WHERE id BETWEEN 1 AND 5 FOR UPDATE;
-- Session B: BEGIN; SELECT * FROM mvcc_wallet WHERE id BETWEEN 4 AND 8 FOR UPDATE;
-- 再交叉 UPDATE / INSERT 同范围行，诱发死锁。
