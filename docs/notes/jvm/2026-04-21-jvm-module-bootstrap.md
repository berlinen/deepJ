# JVM 阶段启动笔记（2026-04-21）

对照：`learning/jvm/TARGET.md`。

---

## 1. 阶段目标（复述）

三周（约每日 4 小时）内完成：

- 能讲清运行时数据区与典型 OOM/栈溢出。
- 能读 GC 日志并做基本调优判断。
- 能用 jstack / jmap / Arthas 做 CPU、内存类问题定位。
- 能解释类加载与双亲委派及常见「破坏」场景。
- 能通过 JVM 专项面试（G1/ZGC/调优方向）。

---

## 2. 四周模块与学习顺序

| 天数（约） | 模块 | 重点 | 面试文档 |
|------------|------|------|----------|
| 第 1–3 天 | 内存结构 | 堆/栈/元空间/分代/OOM 模拟 | `docs/interview/jvm/java-jvm-01-memory.md` |
| 第 4–8 天 | 垃圾回收 | 可达性、算法、收集器、引用、日志 | `docs/interview/jvm/java-jvm-02-gc.md` |
| 第 9–10 天 | 类加载 | 七阶段、双亲委派、SPI/Tomcat | `docs/interview/jvm/java-jvm-03-classloader.md` |
| 第 11–13 天 | 调优与工具 | 参数、jps/jstat/jstack/jmap、CPU 步骤、Arthas | `docs/interview/jvm/java-jvm-04-tuning-tools.md` |

---

## 3. 代码与文档产出（TARGET 预期）

在 `learning/jvm` 下逐步落地：

- `memory/`：`OomDemo.java`、`WeakRefCache.java`
- `gc/`：`GcTuningDemo.java`
- `classloader/`：`HotSwapClassLoader.java`、`SpiDemo.java`
- `tools/`：`ArthasCheatSheet.md`

每完成一个子任务，在本目录追加一篇「命令 + 现象 + 结论」短笔记，便于复现。

---

## 4. 自测 Checklist（来自 TARGET）

完成一项勾一项：

- [ ] 能徒手画出 JVM 内存分区图并标注各区域存什么与常见异常
- [ ] 能看懂 GC 日志，区分 GC 类型与停顿原因
- [ ] 能用 jstack 定位死锁，jmap + MAT 分析内存泄漏
- [ ] 自定义 ClassLoader 与热替换 Demo 可运行
- [ ] 能使用 Arthas watch/trace 做基本诊断
- [ ] 能闭卷回答 `docs/interview/jvm` 中的面试题

---

## 5. 本周建议动作（模块一）

1. 阅读 `java-jvm-01-memory.md`，对照 `TARGET` 画图一遍。
2. 在 `learning/jvm` 下跑通堆 OOM / Metaspace（若环境允许）/ 栈溢出 Demo，记录实际 JVM 参数与报错原文。
3. 练习：`jmap -heap` / `jmap -histo`（本地短进程即可），记下与 MAT 分析的配合关系。
