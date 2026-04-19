# 并发 JUC · 核心面试要点（浓缩）

来源：`learning/concurrency/TARGET.md` 各模块面试题归纳。

---

## JMM / volatile / synchronized

- **`volatile`**：保证**可见性**，并限制部分**有序性**；**不**保证复合操作的原子性（如 `i++`）。
- **`synchronized`**：互斥 + 可见性（释放锁把工作内存刷回主内存的语义）；可重入。
- **指令重排**：编译器/CPU 为优化可能重排，**happens-before** 与内存屏障约束可见顺序。
- **DCL 单例**必须 **`volatile` 实例引用**：防止“对象半初始化就被其他线程看见”。

---

## happens-before（常考）

抓住几条最常用的即可：**程序次序规则**、**volatile 规则**、**锁规则**、**线程 start/join**、**传递性**。

---

## 锁升级（概念题）

偏向锁 → 轻量级锁（自旋/CAS）→ 重量级锁（OS mutex）。面试能讲“竞争加剧会升级、偏向可撤销”即可。

---

## JUC：CAS / ABA / LongAdder

- **CAS**：Compare-And-Swap，底层常见 `Unsafe`；缺点：自旋开销、**ABA**（可用版本号/`AtomicStampedReference`）。
- **`LongAdder`**：分段累加，高并发下常优于 `AtomicLong` 的单一 CAS 热点。

---

## `CountDownLatch` vs `CyclicBarrier`

- **`CountDownLatch`**：一次性计数，常用于“主线程等待 N 个子任务完成”。
- **`CyclicBarrier`**：可重用，线程间互相等待齐步走。

---

## 线程池

- **7 参数**：core/max/keepAlive/queue/threadFactory/handler。
- **不用 `Executors` 默认工厂**：无界队列等易导致任务堆积 OOM（阿里规范常考点）。
- **关闭**：`shutdown` 温和拒绝新任务并执行完队列；`shutdownNow` 尝试中断并返回未执行任务。

---

## 死锁

四个必要条件；修复常见手段：**固定加锁顺序**、`tryLock` 超时、减少锁粒度。

---

## 与仓库代码的映射

| 路径 | 练习点 |
|------|--------|
| `jmm/DclSingleton` | DCL + volatile |
| `jmm/VolatileDemo` | 可见性 |
| `locks/ProducerConsumer` | wait/notify、Condition、BlockingQueue |
| `locks/LocalCache` | ReadWriteLock + TTL |
| `atomic/CounterComparison` | AtomicLong vs LongAdder |
| `pool/ThreadPoolConfig` | 手动线程池参数 |
| `pool/CompletableFutureDemo` | 并行聚合 + 超时兜底 |
| `deadlock/TransferService` | 按序加锁避免死锁 |
