# Deep Java Learning Journey

本项目是一个系统化的 Java 学习仓库，采用“深度学习模式”与“项目驱动”双轨并行。

## 目录结构设计

```text
.
├── projects/               # 六大核心驱动项目
│   ├── 01-rbac-system/     # 项目1：企业权限管理系统 (RBAC)
│   ├── 02-mall-system/     # 项目2：电商交易系统
│   ├── 03-sec-kill/        # 项目3：高并发秒杀系统
│   ├── 04-im-system/       # 项目4：即时通讯 IM 系统
│   ├── 05-ai-knowledge/    # 项目5：Java + AI 企业知识库
│   └── 06-saas-platform/   # 项目6：微服务 SaaS 平台
├── learning/               # 系统知识点深挖 (对应 guide.md 11个阶段)
│   ├── 01-foundation/      # 阶段1：Java 语言基础
│   ├── 02-advanced/        # 阶段2：Java 进阶
│   ├── 03-concurrency/     # 阶段3：并发编程 (JUC)
│   ├── 04-jvm/             # 阶段4：JVM 深度解析
│   ├── 05-database/        # 阶段5：数据库优化 (MySQL/Redis)
│   ├── 06-engineering/     # 阶段6：工程化 (Maven/Git)
│   ├── 07-spring/          # 阶段7：Spring 全家桶
│   ├── 08-microservices/   # 阶段8：微服务与中间件
│   ├── 09-devops/          # 阶段9：运维与云原生
│   ├── 10-architecture/    # 阶段10：高级架构能力
│   └── 11-ai-integration/  # 阶段11：2026 高价值 AI 方向
├── docs/                   # 学习笔记、面试题与设计文档
│   ├── notes/
│   ├── interview/
│   └── planning/           # 包含 task_plan.md, findings.md 等
├── CLAUDE.md               # Claude Code 指令与规范
├── README.md               # 项目主页 (当前文件)
├── doc.md                  # 原始项目路线图
└── guide.md                # 原始技术深度指南
```

## 学习模式：Deep Learning Mode
对于每一个知识点或功能模块，遵循以下流程：
1. **Principles (为什么)**: 理解背后的底层逻辑。
2. **Syntax (怎么写)**: 掌握具体的代码实现。
3. **Code (最佳实践)**: 编写高质量、符合生产标准的测试与代码。
4. **Interview (企业视角)**: 攻克相关的高频面试题。
5. **Exercise (刻意练习)**: 独立完成挑战。
6. **Source (源码延伸)**: 剖析 JDK 或框架源码。

## 核心要求
- **JDK**: 21 (LTS)
- **测试覆盖率**: 80%+
- **开发流**: TDD (测试驱动开发)
- **代码规范**: 严格遵守不可变性、单一职责与安全检查清单。
