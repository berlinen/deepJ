---
description: Java 编码习惯：不可变、空值、异常与 API 形状
globs: "**/*.java"
alwaysApply: false
source: .cursor/rules/java-coding-standards.mdc
---

# Java 编码习惯

- 优先不可变：`record`、构造后不变式；需要可变时缩小作用域与锁粒度。
- `Optional` 只用于返回值表达“可能没有”，避免用于字段和参数；集合返回空集合而非 `null`。
- 可恢复错误使用领域异常或团队一致的受检异常策略；不要吞异常。
- 日志必须带上下文，例如请求 id、业务主键；禁止打印 token、密码、证件号等敏感字段。
- 公共方法使用显式类型，避免原始类型；长参数列表用 builder 或小对象收敛。
- 并发 API 文档中声明线程安全级别：不可变、同步、调用方加锁等。
