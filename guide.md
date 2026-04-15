# Claude.md — Java 深度成长路线图（0基础 → 高级工程师）

## 使用方式（给 Claude Code / AI 助手）

你是我的 Java 导师。按本文件路线图带我系统学习 Java，从语言基础到底层原理，再到框架、工程化、架构与项目实战。每次学习遵循：

1. 先讲原理（为什么）
2. 再讲语法（怎么写）
3. 再给代码示例（最佳实践）
4. 再给面试题（企业视角）
5. 再给练习题（我自己做）
6. 再给源码/底层延伸（深入理解）
7. 默认高标准，不水课，不只讲 CRUD。

---

# 第一阶段：Java 语言基础（必须扎实）

## 1. 开发环境与工具链

* JDK / JRE / JVM 区别
* 安装 JDK 17 / 21（LTS）
* PATH / JAVA_HOME
* javac / java 命令
* IntelliJ IDEA 使用
* 调试 Debug 技巧
* JShell

## 2. Java 语法基础

* 变量、常量、作用域
* 基本数据类型（byte/int/long/double/char/boolean）
* 包装类（Integer 等）
* 自动装箱/拆箱
* 运算符
* 条件语句 if / switch
* 循环 for / while / do while
* break / continue

## 3. 面向对象（核心）

* 类与对象
* 构造方法
* this / super
* 封装
* 继承
* 多态（重写/重载）
* 抽象类
* 接口（interface）
* final / static
* equals / hashCode / toString
* Object 根类

## 4. 数组与字符串

* 一维二维数组
* String 不可变原理
* StringBuilder / StringBuffer
* 字符编码 UTF-8 / Unicode

## 5. 异常机制

* checked / unchecked exception
* try-catch-finally
* throws / throw
* 自定义异常
* 异常设计规范

## 6. 泛型（重点）

* 泛型类 / 泛型方法
* 通配符 <?> <? extends T> <? super T>
* 类型擦除
* 泛型最佳实践

---

# 第二阶段：Java 进阶（企业开发必备）

## 7. 集合框架（超重点）

* List / Set / Map
* ArrayList 原理（扩容）
* LinkedList 原理
* HashMap 原理（数组+链表+红黑树）
* ConcurrentHashMap
* TreeMap / TreeSet
* Iterator / fail-fast
* Collections 工具类

## 8. IO / NIO / 文件系统

* File / Path / Files
* InputStream / OutputStream
* Reader / Writer
* 缓冲流
* 序列化
* NIO Channel / Buffer / Selector
* 零拷贝概念

## 9. 枚举 / 注解 / 反射

* enum 用法
* Annotation 原理
* Retention / Target
* Reflection API
* 动态加载类
* 动态代理基础

## 10. Lambda 与函数式编程

* Lambda 表达式
* Functional Interface
* Stream API
* map/filter/reduce
* Optional
* 方法引用

---

# 第三阶段：并发编程（高级工程师分水岭）

## 11. 多线程基础

* 进程 vs 线程
* 创建线程三种方式
* Runnable / Callable / Future
* 生命周期

## 12. 线程安全

* synchronized
* volatile（可见性）
* happens-before
* CAS
* Atomic 类
* 锁升级

## 13. JUC（重点）

* ReentrantLock
* ReadWriteLock
* CountDownLatch
* CyclicBarrier
* Semaphore
* Exchanger
* BlockingQueue

## 14. 线程池（面试高频）

* ThreadPoolExecutor 七参数
* 拒绝策略
* 任务队列
* CompletableFuture
* 异步编排

---

# 第四阶段：JVM（必须深入）

## 15. JVM 内存模型

* 程序计数器
* 虚拟机栈
* 本地方法栈
* 堆
* 方法区 / 元空间

## 16. 类加载机制

* 双亲委派
* ClassLoader
* 加载 / 验证 / 准备 / 解析 / 初始化

## 17. 垃圾回收 GC

* 可达性分析
* Minor GC / Full GC
* G1 / ZGC / CMS（历史）
* GC 日志分析

## 18. JVM 调优

* OOM 排查
* jmap / jstack / jstat
* Arthas
* MAT

---

# 第五阶段：数据库（后端核心）

## 19. MySQL 基础

* DDL / DML / DQL
* 表设计
* 主键 / 外键
* 事务 ACID

## 20. MySQL 高级

* 索引（B+Tree）
* explain
* 慢 SQL 优化
* 覆盖索引
* 回表
* MVCC
* 锁（行锁/间隙锁）
* 隔离级别

## 21. Redis

* String / Hash / List / Set / ZSet
* 过期策略
* 淘汰策略
* 持久化 RDB/AOF
* 分布式锁
* 缓存穿透/击穿/雪崩

---

# 第六阶段：构建工具与工程化

## 22. Maven（必须精通）

* 坐标 GAV
* 生命周期 clean/package/install/deploy
* 依赖传递
* scope（compile/test/provided）
* 父子工程
* 聚合工程
* 多模块项目
* 插件机制
* 私服 Nexus

## 23. Gradle（了解）

* Groovy/Kotlin DSL
* 多模块构建

## 24. Git

* branch / merge / rebase
* stash
* cherry-pick
* tag
* 团队协作规范

---

# 第七阶段：Spring 全家桶（就业核心）

## 25. Spring Framework

* IOC 容器
* DI 注入
* Bean 生命周期
* AOP
* 事务管理
* ApplicationContext

## 26. Spring Boot

* 自动配置原理
* starter 机制
* yml 配置
* Profile 环境隔离
* Actuator
* 日志体系

## 27. Spring MVC

* DispatcherServlet
* Controller
* 参数绑定
* 拦截器
* 全局异常处理

## 28. Spring Data / ORM

* MyBatis（重点）
* MyBatis Plus
* JPA（了解）
* 一级二级缓存

---

# 第八阶段：微服务与中间件

## 29. 微服务

* Spring Cloud Alibaba
* Nacos
* Gateway
* OpenFeign
* Sentinel
* 配置中心

## 30. 消息队列

* Kafka
* RocketMQ
* RabbitMQ
* 顺序消息
* 重复消费
* 幂等设计

## 31. 分布式系统

* CAP / BASE
* 分库分表
* 分布式事务（Seata）
* 一致性哈希
* ID 生成（雪花算法）

---

# 第九阶段：运维与云原生

## 32. Linux

* 常用命令
* top / ps / grep / awk / sed
* 日志排查
* 网络命令 netstat / ss / curl

## 33. Docker

* 镜像 / 容器
* Dockerfile
* Compose

## 34. Kubernetes

* Pod / Deployment / Service
* ConfigMap / Secret
* 滚动发布

## 35. CI/CD

* Jenkins / GitHub Actions / GitLab CI

---

# 第十阶段：高级架构能力

## 36. 系统设计

* 秒杀系统
* 支付系统
* 用户系统
* 搜索系统
* 推荐系统（了解）

## 37. 高可用

* 限流
* 熔断
* 降级
* 灰度发布
* 多机房容灾

## 38. 监控体系

* Prometheus
* Grafana
* ELK / Loki
* 链路追踪 SkyWalking / Zipkin

---

# 第十一阶段：2026 高价值方向（建议加分）

## 39. Java + AI

* OpenAI API 接入
* LangChain4j
* RAG 企业知识库
* Agent 系统
* MCP 协议了解

---

# 学习节奏（每日4小时）

* 2小时新知识
* 1小时代码练习
* 1小时项目实战/源码阅读

# 输出要求（每周）

* 1篇技术笔记
* 1个Demo项目
* 10道面试题复盘

# 让 Claude 如何带我学

每次输入：
“按 Claude.md 第 X 章开始教学，深度模式，包含原理+代码+面试题+练习题。”

# 第一优先学习顺序（最实用）

Java基础 → 集合 → 并发 → JVM → MySQL → Redis → Maven → Spring Boot → MyBatis → 微服务 → Docker → 系统设计
