---
description: 从 learning/*/TARGET.md 同步 docs 笔记、面试索引与代码产出
globs:
  - "learning/**/TARGET.md"
  - "docs/notes/**"
  - "docs/interview/**"
alwaysApply: false
source: .cursor/rules/learning-target-docs-sync.mdc
---

# TARGET 到文档与产出同步

当用户新开学习阶段、说“开始学 `learning/xxx/TARGET.md`”、或增删改 TARGET 的模块、面试题、预期产出时执行。

三层交付：

- 计划与验收：`learning/<模块>/TARGET.md`
- 面试提炼：`docs/interview/<领域>/README.md` 和 `java-<领域>-NN-主题.md`
- 学习笔记：`docs/notes/<领域>/README.md`、启动笔记、TARGET 学习摘要

同时更新 `docs/interview/README.md` 的阶段索引。

命名约定：

- 面试文件：`docs/interview/<领域>/java-<领域>-NN-简短英文主题.md`
- 笔记文件：`docs/notes/<领域>/yyyy-mm-dd-主题.md`
- 可被 classpath 读取的 SQL / Markdown 资源优先放在 `src/main/resources/learning/<模块>/...`
- 面向用户的 `docs/` 正文默认中文，代码标识符保持英文。

TARGET 摘要应包含阶段定位、总体目标、模块摘要、Checklist、仓库路径映射表。
