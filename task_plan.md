# Task Plan - Java 深度成长集成教学计划

本计划结合了 `guide.md` 的系统理论深度与 `doc.md` 的项目驱动实践。采用“基础巩固 + 项目落地”的双轨并行模式。

## 第一阶段：Java 语言基石与环境 (预计 1-2 个月)
**目标**: 掌握 JDK 21 基础语法，完成第一个生产级 RBAC 权限系统。

- [x] **1.1 环境搭建与 JVM 初探**
    - 内容：JDK 21 安装, PATH/JAVA_HOME 配置, JDK/JRE/JVM 结构。
    - 产出：Hello World, 环境变量快照。
- [ ] **1.2 面向对象编程 (OOP) 深度实战**
    - 内容：在 `learning/01-foundation` 下深入探究类与对象、封装、继承、多态、接口设计。
    - 特色：使用 JDK 21 Record, Sealed Classes。
    - 练习：设计 RBAC 的核心领域模型。
- [ ] **1.3 集合框架与异常处理**
    - 内容：ArrayList/HashMap 原理, Checked/Unchecked 异常。
    - **项目落地 (Project 1)**: 开发 RBAC 权限管理系统核心逻辑 (用户、角色、权限关系处理)。

## 第二阶段：Java 进阶与电商交易系统 (预计 2-3 个月)
**目标**: 深入 IO/NIO、泛型与数据库优化，完成多模块电商后端。

- [ ] **2.1 Java 进阶特性**
    - 内容：泛型、Stream API、Lambda、反射与注解。
- [ ] **2.2 数据库深度优化 (MySQL)**
    - 内容：B+Tree 索引、事务 ACID、Explain 性能分析。
- [ ] **2.3 Redis 缓存实践**
    - 内容：数据类型、购物车缓存实现、分布式锁基础。
- [ ] **项目落地 (Project 2)**: 电商交易系统 (购物车、订单、库存、支付回调)。

## 第三阶段：高并发并发编程与秒杀系统 (预计 2-3 个月)
**目标**: 突破 JUC 并发编程瓶颈，实现抗住 10 万 QPS 的秒杀系统。

- [ ] **3.1 线程安全与 JUC 核心**
    - 内容：synchronized/volatile, ReentrantLock, 线程池 (ThreadPoolExecutor)。
- [ ] **3.2 JVM 底层原理与调优**
    - 内容：内存模型 (JMM), GC 算法 (G1/ZGC), Arthas 线上排查。
- [ ] **3.3 消息队列 (MQ) 异步处理**
    - 内容：Kafka/RocketMQ 削峰填谷, 顺序消息, 幂等设计。
- [ ] **项目落地 (Project 3)**: 高并发秒杀系统 (Lua 脚本扣库存、异步下单、限流降级)。

## 第四阶段：网络编程与 AI 智能化 (预计 2 个月)
**目标**: 掌握 Netty 网络编程，并将大模型集成到 Java 企业级应用。

- [ ] **4.1 网络编程与 Netty**
    - 内容：TCP/IP, WebSocket, Netty Reactor 模型。
- [ ] **4.2 Java + AI 技术栈**
    - 内容：LangChain4j, RAG 架构, 向量数据库。
- [ ] **项目落地 (Project 4 & 5)**: IM 即时通讯系统 + AI 企业知识库。

## 第五阶段：微服务架构与云原生 SaaS (预计 3 个月)
**目标**: 掌握 Spring Cloud 体系，具备从 0 到 1 架构 SaaS 平台的能力。

- [ ] **5.1 微服务生态 (Spring Cloud Alibaba)**
    - 内容：Nacos, Gateway, Sentinel, Seata 分布式事务。
- [ ] **5.2 运维与云原生**
    - 内容：Docker, Kubernetes (K8s), CI/CD (GitHub Actions)。
- [ ] **项目落地 (Project 6)**: 终极微服务 SaaS 平台。

## 第六阶段：面试冲刺与架构总结
- [ ] 全链路面试题复盘 (200+ 高频题)。
- [ ] 个人作品集与 GitHub 仓库优化。
- [ ] 模拟面试与架构方案演练。
