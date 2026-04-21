# 面试笔记 · JVM 深度剖析（阶段四）

来源：`learning/jvm/TARGET.md`。与「内存结构 → 垃圾回收 → 类加载 → 调优与工具」学习顺序一致。

| 文件 | 对应模块 | 说明 |
|------|----------|------|
| [java-jvm-01-memory.md](./java-jvm-01-memory.md) | 模块一：JVM 内存结构 | 运行时数据区、分代、OOM/StackOverflow、逃逸分析 |
| [java-jvm-02-gc.md](./java-jvm-02-gc.md) | 模块二：垃圾回收 | 可达性、算法、收集器、引用、GC 日志与泄漏排查 |
| [java-jvm-03-classloader.md](./java-jvm-03-classloader.md) | 模块三：类加载机制 | 加载阶段、双亲委派、破坏场景、`Class.forName` |
| [java-jvm-04-tuning-tools.md](./java-jvm-04-tuning-tools.md) | 模块四：调优与诊断 | 核心参数、jps/jstat/jstack/jmap、CPU 飙高步骤、Arthas |

补充：JDK/JRE/JVM 入门级问答见 [java-foundation-01-jdk-jre-jvm.md](../foundation/java-foundation-01-jdk-jre-jvm.md)。
