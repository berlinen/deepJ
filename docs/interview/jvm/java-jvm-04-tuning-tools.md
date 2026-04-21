# JVM · 模块四：调优与诊断工具（面试）

来源：`learning/jvm/TARGET.md` 模块四。

---

## 1. 常用 JVM 核心参数有哪些？

**答要点：**

- **堆**：`-Xms`、`-Xmx`（建议生产**设为相同**，避免动态扩容抖动）；`-Xmn` 新生代大小。
- **栈**：`-Xss` 每线程栈大小。
- **元空间**：`-XX:MetaspaceSize`、`-XX:MaxMetaspaceSize`。
- **收集器**：`-XX:+UseG1GC`、`-XX:MaxGCPauseMillis=200`；ZGC：`-XX:+UseZGC`（版本需满足）。
- **GC 日志**：JDK 9+ 常用 `-Xlog:gc*:file=gc.log:time,tags`。
- **OOM 诊断**：`-XX:+HeapDumpOnOutOfMemoryError`、`-XX:HeapDumpPath=...`。

---

## 2. jps / jstat / jstack / jmap 各自做什么？

**答要点：**

| 工具 | 作用 |
|------|------|
| **jps** | 列出本机 Java 进程及主类/参数，拿 **pid** |
| **jstat -gcutil** | 按间隔打印各代使用率、GC 次数与耗时，**线上轻量监控** |
| **jstack** | 打印线程栈，**死锁**、阻塞、CPU 热点配合使用 |
| **jmap -heap / -histo / -dump** | 堆配置、对象直方图、**生成 heap dump** |

**注意**：JDK 9+ 部分场景推荐 **jcmd** 统一入口；生产 dump 需评估 STW 与磁盘。

---

## 3. CPU 飙高线上如何排查？（步骤题）

**答要点：**

1. **top**：找 CPU 高的 **Java 进程 pid**。
2. **top -Hp pid**：找 CPU 高的 **线程 tid**。
3. **tid 转十六进制**：`printf "%x\n" tid`。
4. **jstack pid**：在线程栈中搜 `nid=0x...`，定位到**具体线程栈**与代码行。
5. 可选：**Arthas** `thread`、`trace`、`profiler` 等缩小范围。

---

## 4. 如何用工具排查死锁？

**答要点：**

- **jstack**：输出末尾常有 **"Found one Java-level deadlock"** 及持有锁与等待链。
- **JVisualVM / JMC**：线程面板查看死锁。
- **Arthas**：`thread -b` 找阻塞线程。

---

## 5. Arthas 常用场景？

**答要点：**

- **dashboard**：线程、内存、GC 概览。
- **watch / trace**：观察方法入参、返回值、耗时（**线上慎用**频率与条件）。
- **thread**：线程 CPU、阻塞分析。
- **jad / mc / redefine**：反编译、内存编译、热更新（权限与变更流程需规范）。

**原则**：生产诊断先**采样**、限流，避免影响业务。

---

## 延伸：CMS vs G1 vs ZGC（选型一句话）

- **吞吐量优先**、可接受较长停顿：Parallel 系。
- **平衡与默认**：**G1**（Region、可预测停顿）。
- **极低停顿、大堆**：**ZGC / Shenandoah**（需 JDK 版本与硬件支持评估）。
