---
description: Java 失败用例与缺陷的系统化定位和最小复现
globs: "**/src/test/**/*.java"
alwaysApply: false
source: .cursor/rules/debugging-java.mdc
---

# 调试与失败用例

处理红测、不稳定单测或生产缺陷时：

1. 先读失败断言与堆栈，区分断言失败、环境问题和超时。
2. 缩小到单测或 `main` 级最小复现，避免同时改多处。
3. 必要时用最近提交或 `git bisect` 定位回归。

并发和 flaky 测试：

- 检查 happens-before、共享状态、线程池生命周期。
- 单测避免依赖真实时间；优先抽象时钟或使用 Awaitility。

输出需说明根因、修复、为何不会复发，必要时补测试或文档。
