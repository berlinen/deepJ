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

## AQS（一句话讲清楚）

- **AQS（AbstractQueuedSynchronizer）**：JUC 大量同步器的基础（`ReentrantLock`、`Semaphore`、`CountDownLatch`…），核心是 **state + CLH 队列**，通过 CAS 修改 state，失败线程入队阻塞/唤醒。
- 面试回答抓住三点：**独占/共享**两种获取语义、**队列化阻塞**避免忙等、**可扩展出各种同步器**。

---

## `ReentrantLock` vs `synchronized`

- **可中断**：`lockInterruptibly()` 是 `synchronized` 做不到的。
- **可超时**：`tryLock(timeout)` 更容易避免死锁/长时间等待。
- **公平锁**：`new ReentrantLock(true)`；`synchronized` 没有直接的公平配置。
- **条件队列**：`Condition` 可以按“业务条件”拆分多个等待队列；`wait/notifyAll` 只有一个隐式条件队列。
- 什么时候选 `ReentrantLock`：需要 **超时/中断/多条件队列/公平** 时；否则 `synchronized` 更简单且在现代 JVM 已足够快。

---

## `Condition` vs `wait/notify`

- **`wait/notify`**：只能配合 `synchronized` 的 monitor，且通常 `notifyAll` 更安全但更“吵”。
- **`Condition`**：配合 `Lock`，可以多个 `Condition` 做“精准唤醒”；典型：生产者/消费者分别 `notEmpty`、`notFull`。
- 必考坑：无论哪种，等待都要放在 `while (条件不满足) await/wait`，防止虚假唤醒。

---

## `ReadWriteLock` / `StampedLock`

- **`ReentrantReadWriteLock`**：读共享、写独占；读多写少能提高吞吐。
- **写饥饿**：读锁长期占用可能导致写锁迟迟拿不到（可用公平策略或设计层面控制读占用时长）。
- **`StampedLock`**：支持 **乐观读**（先无锁读，再校验 stamp），读多写少时可能比读写锁更快；但 API 更复杂，且不可重入。
- 面试点：什么时候不用读写锁？如果读临界区很短、竞争不大，读写锁的管理成本可能得不偿失。

---

## `Semaphore`（限流/连接池经典题）

- **语义**：控制“同时访问资源”的并发数量（许可数）。
- **关键 API**：`acquire/release`、`tryAcquire(timeout)`、`availablePermits()`（监控）。
- **典型坑**：`release` 必须配对；要用 `try/finally` 防止泄漏许可。

---

## `CountDownLatch` vs `CyclicBarrier`

- **`CountDownLatch`**：一次性计数，常用于“主线程等待 N 个子任务完成”。
- **`CyclicBarrier`**：可重用，线程间互相等待齐步走。

---

## `Phaser`（进阶同步器）

- **为什么需要**：比 `CyclicBarrier` 更灵活，支持 **动态注册/注销** 参与方，适合多阶段任务编排。
- 面试答法：知道它解决“参与方数量变化”的 barrier 问题即可。

---

## 并发容器（模块二必考补齐）

### `ConcurrentHashMap`（JDK8 常考）

- **核心结构**：数组 + 链表/红黑树；冲突严重时树化（阈值与 table 长度相关）。
- **并发写**：CAS + 分段（bin）粒度锁（`synchronized` 在 bin 上），不是 JDK7 的 Segment。
- **`size()` 准确吗**：并发下是近似值（内部用计数器/叠加策略），不要依赖强一致 size 做业务判断。

### `CopyOnWriteArrayList`

- **读多写少**场景适合；写时复制整份数组，写成本高但读无需加锁且迭代是快照。

### `BlockingQueue`

- `ArrayBlockingQueue`：有界、数组；常见生产者消费者。
- `LinkedBlockingQueue`：可选有界/无界；无界情况下也可能导致任务堆积（线程池里常被追问）。

---

## 线程池

- **7 参数**：core/max/keepAlive/queue/threadFactory/handler。
- **不用 `Executors` 默认工厂**：无界队列等易导致任务堆积 OOM（阿里规范常考点）。
- **关闭**：`shutdown` 温和拒绝新任务并执行完队列；`shutdownNow` 尝试中断并返回未执行任务。

---

## 死锁

四个必要条件；修复常见手段：**固定加锁顺序**、`tryLock` 超时、减少锁粒度。

---

## 诊断与定位（落地话术）

- **jstack**：优先学会看线程状态（`RUNNABLE/BLOCKED/WAITING/TIMED_WAITING`）以及 “Found one Java-level deadlock”。
- **定位顺序**：先确认是否死锁 → 找到互相等待的锁对象/代码行 → 回到代码做“固定顺序/超时/拆锁”。

---

## 与仓库代码的映射

| 路径 | 练习点 |
|------|--------|
| `jmm/DclSingleton` | DCL + volatile |
| `jmm/VolatileDemo` | 可见性 |
| `locks/ProducerConsumer` | wait/notify、Condition、BlockingQueue |
| `locks/LocalCache` | ReadWriteLock + TTL |
| `locks/SemaphoreConnectionPool` | Semaphore 连接池（tryAcquire 超时、许可监控） |
| `locks/ParallelDataLoader` | CountDownLatch 并行加载 + CompletableFuture 改写 |
| `atomic/CounterComparison` | AtomicLong vs LongAdder |
| `pool/ThreadPoolConfig` | 手动线程池参数 |
| `pool/CompletableFutureDemo` | 并行聚合 + 超时兜底 |
| `deadlock/TransferService` | 按序加锁避免死锁 |
