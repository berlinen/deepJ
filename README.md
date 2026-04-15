# Deep Java Learning Journey

> **目标**：从 0 到大厂高级 Java 工程师。双轨并行——**技术深度学习** + **真实项目驱动**。

---

## 目录结构（标准 Maven 多模块工程）

```text
deepJava/
├── learning/                        # Java 技术栈深度学习（多模块 Maven 工程）
│   ├── pom.xml                      # 父 POM，管理所有学习模块
│   ├── foundation/                  # 阶段一：Java 语言基础
│   │   └── src/
│   │       ├── main/java/learning/foundation/
│   │       └── test/java/learning/foundation/
│   ├── advanced/                    # 阶段二：Java 进阶（集合/IO/泛型/函数式）
│   ├── concurrency/                 # 阶段三：并发编程 JUC
│   ├── jvm/                         # 阶段四：JVM 深度剖析
│   ├── database/                    # 阶段五：MySQL + Redis
│   ├── engineering/                 # 阶段六：Maven / Git / 工程化
│   ├── spring/                      # 阶段七：Spring 全家桶
│   ├── microservices/               # 阶段八：微服务与中间件
│   ├── ai-integration/              # 阶段十一：Java + AI（LangChain4j）
│   ├── architecture/                # 阶段十：系统设计与高可用
│   └── devops/                      # 阶段九：Docker / K8s / CI-CD
│
├── projects/                        # 六大核心实战项目（Spring Boot 标准工程）
│   ├── pom.xml                      # 父 POM，统一管理依赖版本
│   ├── rbac-system/                 # 项目一：企业权限管理系统 (RBAC)
│   │   └── src/
│   │       ├── main/java/com/deepjava/rbacsystem/
│   │       ├── main/resources/application.yml
│   │       └── test/java/com/deepjava/rbacsystem/
│   ├── mall-system/                 # 项目二：电商平台系统
│   ├── sec-kill/                    # 项目三：高并发秒杀系统
│   ├── im-system/                   # 项目四：即时通讯系统 (IM)
│   ├── ai-knowledge/                # 项目五：AI 企业知识库 (RAG)
│   └── saas-platform/               # 项目六：多租户 SaaS 平台
│
├── docs/                            # 技术笔记、面试题、规划文档
│   ├── notes/                       # 各阶段学习笔记
│   ├── interview/                   # 高频面试题整理
│   └── planning/                    # 学习规划与进度
│
├── guide.md                         # 完整学习路线图（11 个阶段 39 个主题）
├── CLAUDE.md                        # Claude Code 工作指令与规范
└── README.md                        # 当前文件
```

---

## 学习路线（11 阶段）

按 `guide.md` 规划，优先级顺序如下：

| 阶段 | 主题 | 模块 | 状态 |
|------|------|------|------|
| 一 | Java 语言基础（环境/语法/OOP/异常/泛型）| `learning/foundation` | 🚧 进行中 |
| 二 | Java 进阶（集合/IO/NIO/Lambda/Stream）| `learning/advanced` | ⏳ 待开始 |
| 三 | 并发编程 JUC（线程池/锁/CAS）| `learning/concurrency` | ⏳ 待开始 |
| 四 | JVM 深度剖析（GC/类加载/调优）| `learning/jvm` | ⏳ 待开始 |
| 五 | 数据库（MySQL B+Tree/MVCC + Redis）| `learning/database` | ⏳ 待开始 |
| 六 | 工程化（Maven 多模块/Git 规范）| `learning/engineering` | ⏳ 待开始 |
| 七 | Spring 全家桶（IOC/AOP/Boot/MyBatis）| `learning/spring` | ⏳ 待开始 |
| 八 | 微服务（Spring Cloud Alibaba/Kafka）| `learning/microservices` | ⏳ 待开始 |
| 九 | 运维云原生（Docker/K8s/CI-CD）| `learning/devops` | ⏳ 待开始 |
| 十 | 系统设计（秒杀/支付/限流/熔断）| `learning/architecture` | ⏳ 待开始 |
| 十一 | Java + AI（LangChain4j/RAG/Agent）| `learning/ai-integration` | ⏳ 待开始 |

---

## 实战项目

| # | 项目 | 核心技术 | 对应学习阶段 |
|---|------|---------|------------|
| 1 | **RBAC 权限管理系统** | Spring Boot / Spring Security / JWT / MyBatis Plus | 七 |
| 2 | **电商平台系统** | Spring Boot / MySQL / Redis / 分布式事务 | 七、八 |
| 3 | **高并发秒杀系统** | Redis 预扣库存 / RocketMQ / 分布式锁 / 限流 | 三、八、十 |
| 4 | **即时通讯系统 (IM)** | Netty / WebSocket / 消息持久化 | 三、八 |
| 5 | **AI 企业知识库** | LangChain4j / 向量数据库 / RAG / MCP 协议 | 十一 |
| 6 | **多租户 SaaS 平台** | 多租户隔离 / 数据分片 / 统一权限管控 | 七、八、十 |

---

## 深度学习模式（每个知识点必须走完）

```
1. 原理 (Why)      → 理解底层逻辑，不死记硬背
2. 语法 (Syntax)   → 掌握 Java 21 写法
3. 代码 (Code)     → 生产级实现 + JUnit 5 测试
4. 面试 (Interview)→ 大厂高频题拆解
5. 练习 (Exercise) → 独立动手完成挑战
6. 源码 (Source)   → 剖析 JDK / 框架底层实现
```

---

## 核心技术规范

| 项目 | 要求 |
|------|------|
| **Java 版本** | JDK 21 (LTS) |
| **构建工具** | Maven 多模块（`learning/` + `projects/` 各自独立父 POM）|
| **测试框架** | JUnit 5 + Mockito，覆盖率 **≥ 80%** |
| **开发流** | TDD（红 → 绿 → 重构）|
| **架构规范** | 学习模块用分包结构；实战项目用 DDD 或三层架构 |
| **编码风格** | 不可变优先，函数 < 50 行，文件 < 400 行 |

---

## 快速命令

```bash
# ── learning 模块 ──────────────────────────────────────────
cd learning
mvn clean compile                          # 编译所有模块
mvn test                                   # 运行所有测试
mvn test -pl foundation                    # 只测试 foundation 模块
mvn test -Dtest=ClassName#methodName       # 运行单个测试方法

# ── projects 项目 ──────────────────────────────────────────
cd projects/rbac-system
mvn spring-boot:run                        # 启动 RBAC 系统

# ── 单文件快速验证（无需 Maven）───────────────────────────
javac learning/foundation/src/main/java/learning/foundation/EnvCheck.java
java -cp learning/foundation/src/main/java learning.foundation.EnvCheck
```

---

## 学习节奏

| 每日 4 小时 | 每周产出 |
|-------------|---------|
| 2h 新知识学习 | 1 篇技术笔记（`docs/notes/`）|
| 1h 代码练习 | 1 个 Demo/练习提交 |
| 1h 项目实战/源码阅读 | 10 道面试题复盘（`docs/interview/`）|

---

## 参考文档

- **`guide.md`** — 完整 11 阶段 39 主题学习路线图
- **`CLAUDE.md`** — Claude Code 工作规范（导师角色定义、教学序列、命令速查）
- **`docs/planning/`** — 当前阶段任务计划与进度追踪
