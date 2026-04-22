# 阶段六 · 工程化 — 基于 TARGET 的一页总览

来源：`learning/engineering/TARGET.md`（验收以该文件为准）。  \n关联：面试索引 `docs/interview/engineering/README.md` · Maven 命令速查 `docs/notes/maven-commands.md`。

---

## 1. 阶段定位与周期

| 项 | 内容 |
|----|------|
| 定位 | Maven 多模块 + Git 规范 + CI/CD（大厂协作门槛） |
| 周期 | 约 1 周，每日约 4 小时 |
| 对齐项目 | 所有 `learning/` 与 `projects/` 的构建、测试、发布 |

---

## 2. 总体目标（完成后应能）

- 独立维护 Maven 多模块工程：父 POM、版本管理、依赖冲突排查。  
- 规范使用 Git：分支策略、commit 规范、PR/Review、bisect 定位。  
- 编写 GitHub Actions：JDK 21 + cache + `mvn verify` + 产物上传。  
- 理解语义化版本（SemVer）与发布流程。  

---

## 3. 模块拆解（掌握点 + 实战 + 面试文档）

### 模块一：Maven 多模块（1–3 天）

**必须掌握**：POM 继承与 `dependencyManagement`、模块间依赖、生命周期、插件体系、scope、冲突解决。  

**实战（TARGET）**：完善 `learning` 父 POM：统一版本、**JaCoCo 80%**、编码规范检查。  

**落地状态（仓库现状）**：

- `learning/pom.xml` 已接入 **JaCoCo**（verify 阶段 report + check）与 **P3C/PMD**（verify 阶段 pmd check）。

**面试**：`docs/interview/engineering/java-engineering-01-maven-multi-module.md`。
### 模块二：Git 规范与工作流（4–5 天）

**必须掌握**：Git Flow 分支、Conventional Commits、rebase vs merge、cherry-pick/bisect/stash/reflog。  

**实战（TARGET）**：

- `.gitignore`：忽略 target/、IDE 文件等，避免把产物进仓库。
- commitlint + husky：提交前校验、提交前跑测试。
- bisect：制造 bug 后用二分定位。

**落地状态（仓库现状）**：

- `.gitignore` 已不再忽略 `.github/`。
- PR 模板已补：`.github/PULL_REQUEST_TEMPLATE/pull_request_template.md`。

**面试**：`docs/interview/engineering/java-engineering-02-git-workflow.md`。
### 模块三：GitHub Actions CI（6–7 天）

**必须掌握**：workflow 结构、JDK 21、cache、`mvn verify`、报告上传，CD 基本链路。  

**实战（TARGET）**：为 `learning` 建 CI workflow。  

**落地状态（仓库现状）**：

- `.github/workflows/learning-ci.yml` 已创建：跑 `cd learning && mvn -q verify`，并上传 surefire + jacoco 报告。

**面试**：`docs/interview/engineering/java-engineering-03-github-actions-ci.md`。
---

## 4. 自测 Checklist（来自 TARGET）

- [ ] 父 POM 覆盖率报告可生成，低于阈值会失败（证明门禁生效）  
- [ ] `.gitignore` 完整且不会忽略 `.github/`  
- [ ] commitlint + husky 配置完成（后续补齐）  
- [ ] GitHub Actions CI 可运行，测试结果/报告可查看  
- [ ] 能闭卷回答工程化阶段面试题  

---

## 5. 仓库路径映射（快速跳转）

| TARGET 条目 | 路径 |
|-------------|------|
| 父 POM（覆盖率/质量门禁） | `learning/pom.xml` |
| .gitignore | `.gitignore` |
| PR 模板 | `.github/PULL_REQUEST_TEMPLATE/pull_request_template.md` |
| learning CI | `.github/workflows/learning-ci.yml` |
| 面试索引 | `docs/interview/engineering/README.md` |
| 学习笔记索引 | `docs/notes/engineering/README.md` |

