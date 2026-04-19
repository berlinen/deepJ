# 阶段三：并发编程 JUC — 学习目标与计划

> **定位**：并发是大厂面试的必考硬核。不只是会用 API，而是要理解 CPU 缓存、内存模型、锁的底层实现。
> **预计周期**：4 周（每日 4 小时）
> **对应项目**：projects/sec-kill（高并发秒杀）、projects/rbac-system（线程安全缓存）

---

## 总体目标

完成本阶段后，你必须能做到：
- 解释 JMM 内存模型，说清 happens-before 规则
- 手写线程安全的单例、生产者消费者、读写锁场景
- 正确使用线程池，能根据任务类型计算合理线程数
- 分析并修复一段存在死锁/竞争条件的代码
- 通过大厂并发专项面试题（JUC 方向）

---

## 模块一：线程基础与 JMM（第 1-3 天）

### 必须掌握
- 线程的创建：`Thread`、`Runnable`、`Callable` + `Future`
- 线程状态机：NEW → RUNNABLE → BLOCKED/WAITING/TIMED_WAITING → TERMINATED
- `sleep` vs `wait`：sleep 不释放锁，wait 释放锁并进入等待队列
- **Java 内存模型（JMM）**：
  - 主内存 vs 工作内存
  - 可见性（Visibility）、原子性（Atomicity）、有序性（Ordering）
  - happens-before 规则（8条，必须背）
- `volatile` 关键字：可见性 + 禁止指令重排，不保证原子性
- `synchronized` 实现原理：对象头 Mark Word、Monitor 锁、锁升级（无锁→偏向锁→轻量级锁→重量级锁）

### 实战任务
```java
// 任务 1：双重检查锁单例（DCL Singleton）
// 分析为什么 volatile 是必须的，哪一步会指令重排
// 写出错误版本 + 正确版本，并解释区别

// 任务 2：生产者消费者模式（3种实现）
// 方案A：synchronized + wait/notify
// 方案B：ReentrantLock + Condition
// 方案C：BlockingQueue（ArrayBlockingQueue）
// 对比三种方案的代码复杂度与性能

// 任务 3：演示可见性问题
// 主线程修改 flag，子线程读取 flag 无法感知（不加 volatile）
// 加上 volatile 后问题解决
// 用 javap 查看字节码，理解 volatile 的内存屏障
```

### 面试题
1. `volatile` 能保证线程安全吗？为什么？
2. `synchronized` 和 `volatile` 的区别？
3. 什么是指令重排？JVM 在什么情况下会重排指令？
4. happens-before 有哪些规则？请列出并解释。
5. 锁升级的过程是什么？偏向锁、轻量级锁、重量级锁的区别？

---

## 模块二：JUC 核心工具（第 4-8 天）

### 必须掌握

#### Lock 体系
- `ReentrantLock`：可重入、可中断、可超时、公平/非公平
- `ReadWriteLock` / `ReentrantReadWriteLock`：读共享、写独占
- `StampedLock`（Java 8）：乐观读，性能优于 ReadWriteLock
- `Condition`：精准唤醒，比 `notifyAll` 更细粒度

#### 原子类
- `AtomicInteger`、`AtomicLong`、`AtomicReference`
- CAS 原理：`compareAndSet`，底层 `Unsafe.compareAndSwapInt`
- ABA 问题：`AtomicStampedReference` 解决
- `LongAdder` vs `AtomicLong`：高并发下 `LongAdder` 分段计数更高效

#### 并发容器
- `ConcurrentHashMap`（JDK8 实现原理，必须深入）
- `CopyOnWriteArrayList`：写时复制，迭代快照
- `BlockingQueue`：`ArrayBlockingQueue`（有界）、`LinkedBlockingQueue`（无界）、`PriorityBlockingQueue`

#### 同步工具
- `CountDownLatch`：一次性，主线程等待 N 个子任务完成
- `CyclicBarrier`：可重用，N 个线程互相等待
- `Semaphore`：信号量，限流（最多 N 个线程同时访问）
- `Phaser`：可动态注册的栅栏（进阶）

### 实战任务
```java
// 任务 1：用 ReentrantReadWriteLock 实现线程安全的本地缓存
// - 读操作共享锁，并发读不阻塞
// - 写操作独占锁
// - 支持 TTL 过期（结合 ScheduledExecutorService 定时清理）
// - 完整的并发测试（多线程同时读写）

// 任务 2：用 Semaphore 实现数据库连接池
// - 最大连接数为 maxSize
// - acquire() 获取连接，release() 归还
// - 超时等待：tryAcquire(timeout, TimeUnit)
// - 连接池监控：当前可用连接数

// 任务 3：用 CountDownLatch 实现并行数据加载
// - 同时加载用户数据、角色数据、权限数据（各一个线程）
// - 三个数据全部加载完成后，合并构建权限树
// - 使用 CompletableFuture 改写，对比代码风格
```

### 面试题
1. `ReentrantLock` 和 `synchronized` 的区别？什么时候用 `ReentrantLock`？
2. CAS 是什么？有什么缺点？如何解决 ABA 问题？
3. `LongAdder` 比 `AtomicLong` 高效在哪里？
4. `CountDownLatch` 和 `CyclicBarrier` 的区别？
5. `ConcurrentHashMap` 在 JDK8 中如何保证线程安全？`size()` 是准确的吗？

---

## 模块三：线程池（第 9-11 天，重中之重）

### 必须掌握
- `ThreadPoolExecutor` 7 个核心参数：
  - `corePoolSize`、`maximumPoolSize`、`keepAliveTime`、`unit`
  - `workQueue`（任务队列）、`threadFactory`、`rejectionHandler`
- 线程池工作流程：核心线程 → 队列 → 非核心线程 → 拒绝策略
- 四种拒绝策略：`AbortPolicy`（默认）、`CallerRunsPolicy`、`DiscardPolicy`、`DiscardOldestPolicy`
- 线程数计算公式：
  - CPU 密集型：`N_threads = N_cpu + 1`
  - IO 密集型：`N_threads = N_cpu × (1 + Wait_time / Compute_time)`
- `ScheduledThreadPoolExecutor`：定时任务
- `CompletableFuture`：异步编排，`thenApply`、`thenCompose`、`thenCombine`、`allOf`、`anyOf`
- 为什么不能用 `Executors.newFixedThreadPool`：队列无界，OOM 风险

### 实战任务
```java
// 任务 1：手动配置线程池（禁止使用 Executors 工厂方法）
// 为 RBAC 系统配置两个线程池：
// - businessPool：处理业务请求（IO 密集型）
// - scheduledPool：定时任务（清理过期 token、同步权限数据）
// 要求：自定义 ThreadFactory（线程命名），自定义拒绝策略（记录日志）

// 任务 2：用 CompletableFuture 并行查询
// 场景：用户详情页需要同时查询：基本信息、角色列表、最近登录记录
// 三个查询并行执行，全部完成后组合返回
// 任意一个超过 200ms 则返回缓存数据

// 任务 3：实现一个简单的任务调度框架
// 支持 cron 表达式触发
// 任务执行超时自动中断
// 任务失败自动重试（最多 3 次）
```

### 面试题
1. 线程池的核心参数有哪些？工作流程是什么？
2. 为什么阿里规范禁止使用 `Executors` 创建线程池？
3. 如何合理设置线程池大小？CPU 密集型和 IO 密集型有何不同？
4. `CompletableFuture` 和 `Future` 的区别？
5. 线程池如何优雅关闭？`shutdown` 和 `shutdownNow` 的区别？

---

## 模块四：死锁与性能诊断（第 12-13 天）

### 必须掌握
- 死锁产生的四个必要条件：互斥、持有并等待、不可剥夺、循环等待
- 死锁预防：固定加锁顺序、超时释放、`tryLock`
- 工具使用：`jstack` 查看线程状态和死锁、`jvisualvm` 监控线程
- 活锁（Livelock）与饥饿（Starvation）的区别

### 实战任务
```java
// 任务 1：构造死锁场景，用 jstack 定位并修复
// 转账场景：Account A 向 Account B 转账，同时 B 向 A 转账
// 用账户 ID 排序保证加锁顺序一致，消除死锁

// 任务 2：用 VisualVM 或 Arthas 诊断线程问题
// 观察线程池满载时的状态
// 识别 BLOCKED/WAITING 的线程并分析原因
```

---

## 完成标准（自测 Checklist）

- [ ] DCL 单例的 volatile 必要性能清晰解释
- [ ] 三种生产者消费者实现均可手写
- [ ] 本地缓存（ReadWriteLock 版）已实现，并发测试通过
- [ ] Semaphore 连接池（acquire / tryAcquire / release / 可用许可监控）已实现
- [ ] CountDownLatch 与 CompletableFuture 并行加载 + 合并已实现并可对比
- [ ] 线程池参数配置合理，有自定义 ThreadFactory 和拒绝策略
- [ ] CompletableFuture 并行查询已实现
- [ ] 能用 jstack 识别死锁
- [ ] 所有代码通过 `mvn test`，覆盖率 ≥ 80%

---

## 预期产出文件

```
src/main/java/learning/concurrency/
├── jmm/
│   ├── VolatileDemo.java
│   └── DclSingleton.java
├── locks/
│   ├── ProducerConsumer.java
│   ├── LocalCache.java
│   ├── SemaphoreConnectionPool.java
│   └── ParallelDataLoader.java
├── atomic/
│   └── CounterComparison.java
├── pool/
│   ├── ThreadPoolConfig.java
│   └── CompletableFutureDemo.java
└── deadlock/
    ├── DeadlockDemo.java
    └── TransferService.java
```
