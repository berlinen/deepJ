---
description: Java TDD：红绿重构、测试分层与 Mockito 边界
globs: "**/src/main/java/**/*.java"
alwaysApply: false
source: .cursor/rules/tdd-java.mdc
---

# TDD

编写或修改业务代码时，默认测试先行或紧随其后，覆盖率目标与 `AGENTS.md` 保持一致。

1. 红：先写失败用例，断言行为而非实现细节。
2. 绿：用最小实现让测试通过。
3. 重构：去重、改善命名，保持测试通过。

测试规则：

- 测试命名使用 `方法名_场景_期望` 或中文 `@DisplayName`。
- 覆盖 null、空集合、边界值、异常路径；并发代码覆盖可见性和生命周期。
- 使用 `@ParameterizedTest` / `@CsvSource` 覆盖等价类，避免复制粘贴单测。
- Mockito 只 mock 外部边界，例如 HTTP、DB、时钟、随机源；不要 mock 被测类自身逻辑。
- 优先状态断言；只有副作用契约必要时才验证交互。
