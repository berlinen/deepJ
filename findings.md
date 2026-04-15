# 调研发现 - Java 深度学习之旅

## 项目背景
- **目标**: 12-18 个月内从零基础成长为 Java 高级工程师。
- **教学方法**: 集成“深度学习模式”（原理 -> 语法 -> 代码 -> 面试 -> 练习 -> 源码）与“项目驱动成长”。
- **核心技术栈**: JDK 21, Spring Boot 3.x, Spring Cloud Alibaba, MySQL, Redis, Kafka/RocketMQ, LangChain4j。

## 技术要求 (整合自 guide.md 与 doc.md)
1. **基础**: JDK 21, JVM 内部原理, 面向对象 (OOP), 集合框架, IO/NIO。
2. **进阶**: 并发编程 (JUC), JVM 调优, MySQL 优化, Redis 模式。
3. **框架**: Spring Boot, MyBatis Plus, Spring Cloud Alibaba。
4. **项目路线图**:
    - 项目 1: RBAC 权限系统 (侧重 Java 基础与 Spring Boot 入门)
    - 项目 2: 电商交易系统 (侧重 Java 进阶, MySQL, Redis)
    - 项目 3: 秒杀系统 (侧重并发编程, MQ, 高可用)
    - 项目 4: IM 即时通讯系统 (侧重网络编程, Netty)
    - 项目 5: AI 企业知识库 (侧重 Java + AI, LangChain4j, RAG)
    - 项目 6: SaaS 微服务平台 (侧重架构设计, CI/CD, K8s)

## 环境发现
- **平台**: Darwin (macOS)。
- **工具**: JDK 21.0.10 已就绪。
- **目录结构**: `learning/01-foundation` 包含环境验证代码。
- **Java 路径**: 需要在执行时确保 `JAVA_HOME` 指向 JDK 21。
- **规则**: 遵循 Deep Learning Mode，在各阶段目录内深挖。
