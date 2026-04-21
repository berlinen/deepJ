# JVM 诊断速查（jmap / jstack / jstat / Arthas）

配合 `learning/jvm/TARGET.md` 模块一、二、四实战。

---

## 1. jmap（堆直方图与 dump）

```bash
jps -l
jmap -heap <pid>
jmap -histo:live <pid> | head -30
jmap -dump:format=b,file=heap.hprof <pid>
```

- **MAT**：打开 `heap.hprof`，Dominator Tree 找占用大户与 GC Roots 引用链。
- **注意**：大堆 dump 会 STW 且占磁盘；生产优先 **HeapDumpOnOutOfMemoryError** 或复制流量到预发分析。

---

## 2. jstat（GC 与分代）

```bash
jstat -gcutil <pid> 1000
```

关注 **E/S0/S1/O/M** 使用率、**YGC/YGCT/FGC/FGCT**；泄漏场景常见老年代 **O** 持续抬升、**FGC** 频繁。

---

## 3. CPU 飙高（与 `CpuBurnDemo` 配套）

1. `top` 找 Java **pid**  
2. `top -Hp <pid>` 找高 CPU **tid**（十进制）  
3. `printf '%x\n' <tid>` 得到十六进制  
4. `jstack <pid>` 搜索 `nid=0x<hex>`，对齐到线程名与栈顶方法  

---

## 4. Arthas（示例）

[Arthas](https://arthas.aliyun.com/) 需单独下载 `arthas-boot.jar`，attach 到目标 pid。

```bash
java -jar arthas-boot.jar <pid>
dashboard
thread -n 5
thread <tid>
trace com.example.Service targetMethod '#cost>10'
watch com.example.Service targetMethod '{params,returnObj}' -x 2
```

生产使用：**限制采样**、加条件（耗时阈值）、变更需流程与权限。

---

## 5. 收集器对比实验（与 `GcTuningDemo`）

同一压测程序（如 `allocate` 模式）切换 JVM，记录 **GC 日志** 与业务 **P99**（可用 JMeter 等）。

| 收集器 | 示例参数（JDK 21） |
|--------|-------------------|
| G1（默认） | `-XX:+UseG1GC -Xms512m -Xmx512m -XX:MaxGCPauseMillis=200` |
| ZGC | `-XX:+UseZGC -Xms512m -Xmx512m` |
| Parallel（吞吐） | `-XX:+UseParallelGC -Xms512m -Xmx512m` |

GC 日志（JDK 9+）：

```text
-Xlog:gc*:file=gc.log:time,tags
```

可将 `gc.log` 上传到 [GCEasy](https://gceasy.io) 做可视化对比。

---

## 6. 本模块自带入口

| 类 | 用途 |
|----|------|
| `learning.jvm.memory.OomDemo` | heap / stack / metaspace |
| `learning.jvm.gc.GcTuningDemo` | allocate / leak / compare |
| `learning.jvm.classloader.HotSwapClassLoader` | 热替换语义演示 |
| `learning.jvm.classloader.SpiDemo` | JDBC + TCCL |
| `learning.jvm.tools.CpuBurnDemo` | CPU 忙等 |

Maven 示例：

```bash
cd learning/jvm
mvn -q exec:java -Dexec.mainClass=learning.jvm.tools.CpuBurnDemo -Dexec.args=2
```
