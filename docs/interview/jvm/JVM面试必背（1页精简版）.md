# JVM面试必背（1页精简版）

核心：只背必考、不记冗余，面试前10分钟过一遍，足够应对80% Java岗JVM提问

## 一、核心概念（必背）

- 堆：存储对象，分新生代（Eden:S0:S1=8:1:1）、老年代；核心参数 `\-Xms`（初始）、`\-Xmx`（最大），生产建议设相等

- 栈：线程私有，存储栈帧（局部变量、方法调用）；参数 `\-Xss`，太小易StackOverflow

- 元空间（JDK8\+）：存类信息、常量，替代永久代；参数 `\-XX:MetaspaceSize`、`\-XX:MaxMetaspaceSize`

- OOM：堆/元空间/栈满导致；StackOverflow：递归太深/栈太小

## 二、垃圾回收（必考）

- GC算法：标记\-清除（碎片多）、标记\-复制（新生代用，无碎片）、标记\-整理（老年代用）

- 收集器：主流G1（`\-XX:\+UseG1GC`），目标停顿 `\-XX:MaxGCPauseMillis=200`；低延迟用ZGC（JDK15\+）

- 对象回收：可达性分析（根节点：栈引用、静态变量）；弱引用（无强引用时GC回收，适合缓存）

- 对象年龄：每熬过1次Minor GC年龄\+1，默认15岁晋升老年代

## 三、类加载（必考）

- 双亲委派：类加载时先交给父类加载，父类加载不了再自己加载

- 加载器层级：启动类加载器（Bootstrap）→ 扩展类加载器 → 应用类加载器

- 目的：安全（防止核心类被篡改）、保证类唯一、避免重复加载

- static变量：类加载初始化阶段（\&lt;clinit\&gt;方法）；final static编译期常量（常量池）、运行时常量（初始化阶段）

## 四、常用工具（必考）

- jps：查看Java进程PID（基础）

- jstat：监控GC/内存（`jstat \-gcutil PID 1000`）

- jstack：导出线程快照，排查死锁、CPU高（`jstack PID \&gt; thread\.txt`）

- jmap：导出堆快照、查看对象分布，排查OOM/内存泄漏（`jmap \-dump:format=b,file=heap\.hprof PID`）

## 五、线上排查（必考步骤）

### 1\. CPU飙高

1. top → 找CPU高的Java进程PID

2. top \-Hp PID → 找高CPU线程TID

3. printf \&\#34;%x\\n\&\#34; TID → 转十六进制

4. jstack PID → 搜nid=0x\.\.\.，定位代码行

### 2\. 内存泄漏/OOM

1. jps找PID → jstat监控老年代使用率（持续涨）

2. jmap导出堆快照 → MAT分析Dominator Tree，定位泄漏源（如静态Map）

## 六、高频补充（加分）

- 内存泄漏常见原因：静态集合持有对象、线程池未关闭、资源未释放

- GC日志：JDK9\+`\-Xlog:gc\*:file=gc\.log:time,tags`

- OOM诊断：`\-XX:\+HeapDumpOnOutOfMemoryError`（自动导出快照）

> （注：文档部分内容可能由 AI 生成）
