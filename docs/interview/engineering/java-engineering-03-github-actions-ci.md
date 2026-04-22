# 工程化 · 模块三：GitHub Actions CI（面试）

来源：`learning/engineering/TARGET.md` 模块三。

---

## 1. Workflow 的基础结构是什么？

**答要点：**

- **触发器**：`on`（push / pull_request / schedule / workflow_dispatch 等）
- **job**：在指定 runner 上运行（如 `ubuntu-latest`）
- **steps**：按顺序执行，既可 `uses` 复用 action，也可 `run` 执行命令

---

## 2. Java 项目 CI 里最关键的 5 步是什么？

**答要点：**

1. checkout 代码（`actions/checkout`）  
2. 安装 JDK（`actions/setup-java`，固定版本，如 21）  
3. Maven 缓存（`cache: maven`）  
4. 执行 `mvn verify`（编译 + 单测 + 质量门禁/覆盖率）  
5. 上传测试报告/覆盖率报告（`actions/upload-artifact`）  

---

## 3. 为什么推荐跑 `mvn verify` 而不是 `mvn test`？

**答要点：**

- `verify` 覆盖生命周期更完整：除单测外，还会跑绑定在 `verify` 的质量插件（如 JaCoCo check、PMD 等）。
- 保证本地/CI 对齐：开发提交前与 CI 跑同一条命令，减少「本地过、CI 挂」。

---

## 4. 本仓库的 CI 在哪里？跑了什么？

**答要点：**

- Workflow：`.github/workflows/learning-ci.yml`
- 触发：push/PR 且路径命中 `learning/**`
- 核心命令：`cd learning && mvn -q verify`
- 制品：上传 `surefire-reports` 与 `jacoco` 报告，便于 review 与排障

