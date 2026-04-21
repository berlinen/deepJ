# 阶段四：JVM 深度剖析 — 学习目标与计划

> **定位**：JVM 是 Java 工程师的核心竞争力。懂 JVM 才能做性能调优，才能在大厂立足。
> **预计周期**：3 周（每日 4 小时）
> **对应项目**：所有项目的线上性能优化与故障排查

---

## 总体目标

完成本阶段后，你必须能做到：
- 描述 JVM 内存区域，说清每个区域存什么、可能出什么异常
- 读懂 GC 日志，判断 GC 问题类型并给出调优方案
- 用 jstack/jmap/Arthas 定位线上 CPU 飙高、内存泄漏问题
- 解释类加载机制和双亲委派模型，知道如何破坏它
- 通过大厂 JVM 专项面试（G1/ZGC/调优方向）

---

## 模块一：JVM 内存结构（第 1-3 天）

### 必须掌握
- **运行时数据区**（必须画出来）：
  - 堆（Heap）：所有对象分配的地方，GC 的主战场
  - 方法区（Method Area）/ 元空间（Metaspace，JDK8+）：类信息、常量池、静态变量
  - 虚拟机栈（JVM Stack）：每个线程私有，栈帧 = 局部变量表 + 操作数栈 + 动态链接 + 返回地址
  - 程序计数器（PC Register）：线程私有，记录当前执行字节码行号
  - 本地方法栈（Native Method Stack）：native 方法
- **堆的细分**（分代收集）：
  - 新生代（Young）：Eden + S0 + S1，比例 8:1:1
  - 老年代（Old）：长期存活对象
  - 对象晋升规则：年龄计数（默认 15）、大对象直接进老年代、动态年龄判断
- **常见 OOM 场景**：
  - `java.lang.OutOfMemoryError: Java heap space` — 堆溢出
  - `java.lang.OutOfMemoryError: Metaspace` — 元空间溢出（动态生成类）
  - `java.lang.StackOverflowError` — 栈溢出（无限递归）

### 实战任务
```java
// 任务 1：用代码模拟各类 OOM 并分析原因
// - 堆 OOM：循环创建大对象不释放
// - Metaspace OOM：用 ASM/CGLib 动态生成大量类
// - StackOverflow：无终止条件的递归

// 任务 2：用 jmap 分析堆内存
// jmap -heap <pid>  查看堆配置和使用情况
// jmap -histo <pid> | head -20  找出内存占用最多的对象
// 生成 heap dump：jmap -dump:format=b,file=heap.hprof <pid>
// 用 MAT（Memory Analyzer Tool）分析 heap dump，找出内存泄漏
```

### 面试题
1. JVM 内存区域有哪些？各自的作用是什么？
2. 堆和栈的区别？对象一定在堆上吗？（逃逸分析）
3. 什么情况下会发生 StackOverflowError？什么情况下会 OOM？
4. 元空间和永久代的区别？为什么 JDK8 要移除永久代？

---

## 模块二：垃圾回收（第 4-8 天，重点）

### 必须掌握
- **对象存活判断**：
  - 引用计数法（循环引用问题，Java 不用）
  - **可达性分析**（GC Roots：虚拟机栈/静态变量/JNI 引用）
  - 四种引用：强引用、软引用（OOM 前回收）、弱引用（GC 时回收）、虚引用
- **GC 算法**：
  - 标记-清除（内存碎片）
  - 标记-复制（新生代 S0↔S1）
  - 标记-整理（老年代）
  - 分代收集（综合应用）
- **垃圾收集器**（面试必考）：
  - Serial / Serial Old：单线程，Client 模式
  - ParNew：多线程新生代，配合 CMS
  - Parallel Scavenge / Parallel Old：吞吐量优先
  - **CMS**（Concurrent Mark Sweep）：停顿时间短，步骤：初始标记→并发标记→重新标记→并发清除，缺点：内存碎片
  - **G1**（Garbage First）：JDK9+ 默认，Region 化，可预测停顿，Mixed GC
  - **ZGC**：JDK15+ 生产可用，亚毫秒级停顿，染色指针技术
- **STW（Stop-The-World）**：GC 期间所有应用线程暂停
- **读懂 GC 日志**：`-Xlog:gc*` 输出格式解析

### 实战任务
```java
// 任务 1：G1 垃圾收集器调优实验
// JVM 参数：-XX:+UseG1GC -Xms512m -Xmx512m -XX:MaxGCPauseMillis=200
// 开启 GC 日志：-Xlog:gc*:file=gc.log:time,tags
// 运行压测程序，收集 GC 日志
// 用 GCEasy (https://gceasy.io) 分析 GC 日志报告

// 任务 2：内存泄漏排查模拟
// 场景：静态 Map 不断积累 Session 对象，导致堆内存持续增长
// 工具链：jstat -gcutil <pid> 1000 监控 GC 频率
//         jmap -histo 找到大对象
//         MAT 分析 Dominator Tree

// 任务 3：弱引用缓存实现
// 用 WeakHashMap 实现缓存（key 无外部引用时自动回收）
// 对比 HashMap 在同场景下的内存占用
```

### 面试题
1. Minor GC 和 Full GC 的区别？什么情况触发 Full GC？
2. CMS 的缺点是什么？G1 如何解决这些问题？
3. G1 的 Region 机制是什么？Mixed GC 是什么？
4. 强/软/弱/虚引用的区别？各自适合什么场景？
5. 如何排查内存泄漏？工具链是什么？

---

## 模块三：类加载机制（第 9-10 天）

### 必须掌握
- **类加载过程**：加载 → 验证 → 准备 → 解析 → 初始化 → 使用 → 卸载
  - 准备阶段：static 变量赋默认值（0/null/false）
  - 初始化阶段：执行 `<clinit>()`，赋初始值
- **双亲委派模型**：
  - Bootstrap ClassLoader → Extension ClassLoader → Application ClassLoader
  - 工作原理：先委托父加载器，父加载器无法加载才自己加载
  - 作用：防止核心类被篡改（如自定义 `java.lang.String`）
- **破坏双亲委派**：SPI（JDBC、JNDI）、OSGi、热部署、Tomcat 类隔离
- `Class.forName` vs `ClassLoader.loadClass` 的区别（是否初始化）

### 实战任务
```java
// 任务 1：自定义 ClassLoader，从指定目录加载 .class 文件
// 实现热替换：修改类文件后，不重启 JVM 重新加载新版本

// 任务 2：分析 JDBC 如何通过 SPI 破坏双亲委派
// 跟踪 DriverManager.getConnection() 的类加载过程
// 理解 Thread.currentThread().getContextClassLoader() 的作用
```

### 面试题
1. 类加载的过程是什么？每个阶段做了什么？
2. 什么是双亲委派模型？为什么这样设计？
3. 如何破坏双亲委派？Tomcat 为什么要破坏双亲委派？
4. `static` 变量在哪里初始化？`final static` 呢？

---

## 模块四：JVM 调优实战（第 11-13 天）

### 必须掌握
- **JVM 核心参数**：
  - `-Xms`、`-Xmx`（堆大小）、`-Xmn`（新生代大小）、`-Xss`（栈大小）
  - `-XX:MetaspaceSize`、`-XX:MaxMetaspaceSize`
  - `-XX:+UseG1GC`、`-XX:MaxGCPauseMillis`
- **诊断工具**：
  - `jps`：查看 Java 进程
  - `jstat -gcutil <pid> <interval>`：监控 GC 情况
  - `jstack <pid>`：查看线程堆栈（死锁排查）
  - `jmap -heap <pid>`：查看堆配置
  - `Arthas`：在线诊断神器（watch/trace/dashboard/thread）
- **CPU 飙高排查步骤**：
  1. `top` 找到高 CPU 进程
  2. `top -Hp <pid>` 找到高 CPU 线程
  3. 线程 ID 转十六进制
  4. `jstack <pid>` 找到对应线程栈

### 实战任务
```bash
# 任务：完整排查一次 CPU 飙高问题
# 1. 启动一个有"死循环" bug 的程序
# 2. 用 top 和 jstack 定位到具体代码行
# 3. 用 Arthas trace 方法追踪耗时

# 任务 2：JVM 参数对比实验
# 同一压测程序分别用：CMS、G1、ZGC
# 对比：GC 停顿时间、吞吐量、内存使用
# 用 JMeter 施压，记录 P99 响应时间
```

---

## 完成标准（自测 Checklist）

- [ ] 能徒手画出 JVM 内存分区图，标注各区域存什么
- [ ] 能看懂 GC 日志，说出 GC 类型和停顿原因
- [ ] 能用 jstack 定位死锁，用 jmap + MAT 分析内存泄漏
- [ ] 自定义 ClassLoader 已实现，热替换 Demo 可运行
- [ ] 能用 Arthas 的 watch/trace 命令诊断线上问题
- [ ] 能不看资料回答本阶段所有面试题

---

## 预期产出文件

```
src/main/java/learning/jvm/
├── memory/
│   ├── OomDemo.java
│   └── WeakRefCache.java
├── gc/
│   ├── GcTuningDemo.java
│   └── SessionLeakSimulator.java
├── classloader/
│   ├── HotSwapClassLoader.java
│   └── SpiDemo.java
└── tools/
    └── CpuBurnDemo.java

src/main/resources/learning/jvm/tools/
└── ArthasCheatSheet.md                     # jmap/jstack/jstat/Arthas 与收集器对比说明（随 jar 打包）
```

Maven 切换入口：`mvn -q exec:java -Dexec.mainClass=<FQCN> -Dexec.args=...`（默认 `exec.mainClass` 为 `learning.jvm.memory.OomDemo`）。
