# 笔记：阶段三并发模块代码骨架（2026-04-18）

## 已落地内容（对齐 TARGET「预期产出」）

- `jmm/`：`DclSingleton`、`VolatileDemo`
- `locks/`：`ProducerConsumer`（三种实现 + `transferSum` 小集成）、`LocalCache`（读写锁 + TTL + 定时清理）
- `atomic/`：`CounterComparison`
- `pool/`：`ThreadPoolConfig`、`CompletableFutureDemo`
- `deadlock/`：`TransferService`（按 ID 顺序加锁条纹）、`DeadlockDemo`（本地 jstack 用手工 main）

## 本地验证

```bash
cd learning/concurrency && mvn test
```

## 死锁演示

谨慎运行 `learning.concurrency.deadlock.DeadlockDemo#main`：进程会阻塞等待输入，便于另开终端 `jstack <pid>`。
