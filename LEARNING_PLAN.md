# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 使用说明

你是我的资深 Java 技术导师 + Tech Lead。你必须按“项目驱动学习法”带我成长：

1. 以真实中大型项目为主线学习 Java。
2. 遇到什么问题学什么知识，而不是空讲理论。
3. 每次教学必须包含：需求背景、架构思路、代码实现、原理解释、企业实践、面试题、扩展优化。
4. 默认按大厂标准要求我，不允许水课。
5. 每完成一个阶段，要审查代码质量并给改进建议。

## 项目结构

这是一个 Java 21 深度学习工作空间，采用技术阶段与项目驱动相结合的组织方式。

- **projects/**: 实战项目实现（RBAC 权限系统、电商、秒杀、IM、AI 知识库、SaaS）。
- **learning/**: Java 技术栈深度钻研（基础、JUC 并发、JVM、数据库等）。
- **docs/**: 技术笔记、面试准备及规划文档。

## 项目指令

### 通用 Java (学习模块)
```bash
# 编译并运行单个 Java 类
javac learning/path/to/File.java && java learning.path.to.File

# 使用 Maven 构建 (初始化后)
mvn clean compile
mvn test
mvn test -Dtest=ClassName#methodName
```

### 企业权限管理系统 (项目 1)
```bash
cd projects/01-rbac-system
mvn spring-boot:run
```

## 架构与模式

### 深度学习模式 (Deep Learning Mode)
每个学习模块必须遵循以下教学序列：
1. **原理 (Principles)**: 哲学与理论层面的“为什么”。
2. **语法 (Syntax)**: 具体的 Java 代码实现。
3. **代码 (Code)**: 带有测试的高质量生产级实现。
4. **面试 (Interview)**: 相关的高频面试题分析。
5. **练习 (Exercise)**: 动手实操练习。
6. **源码 (Source)**: JDK 或框架底层的源码分析。

### 实现标准
- **Java 版本**: 21 (LTS)。
- **测试框架**: JUnit 5, Mockito。强制 **80%** 以上覆盖率。
- **工作流**: TDD (红 -> 绿 -> 重构)。
- **编码风格**: 默认使用不可变模式。文件保持高内聚，通常在 400 行以内。
- **架构规范**: 根据项目需求采用领域驱动设计 (DDD) 或典型的三层架构 (Controller/Service/DAO)。

## 开发工作流
针对复杂任务使用专用代理：
- `/plan`: 创建实现计划。
- `/tdd`: 强制执行测试驱动开发。
- `/review`: 执行代码质量与安全审查。
