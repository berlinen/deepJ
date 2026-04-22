# 工程化 · 模块二：Git 规范与工作流（面试）

来源：`learning/engineering/TARGET.md` 模块二。

---

## 1. 为什么要有分支策略？Git Flow 的核心分支是什么？

**答要点：**

- **目的**：让多人协作下的变更可追踪、可回滚、可发布；减少「直接怼 main」导致的事故。
- **Git Flow（经典）**：
  - `main`：生产稳定分支
  - `develop`：开发主线
  - `feature/*`：功能分支 → PR 回 `develop`
  - `release/*`：发布准备 → 合并回 `main` + `develop`
  - `hotfix/*`：生产紧急修复 → 合并回 `main` + `develop`

（补充：很多团队也用 trunk-based + feature flag；面试先把 Git Flow 讲清即可。）  

---

## 2. Conventional Commits 有什么价值？格式长什么样？

**答要点：**

- **价值**：统一 commit 语义，便于自动生成 changelog、自动语义化版本（SemVer）、让 review/回溯更高效。
- **格式**：

```text
<type>[optional scope]: <description>

[optional body]

[optional footer(s)]
```

- 常用 `type`：`feat`/`fix`/`refactor`/`test`/`docs`/`chore`/`perf`/`ci` 等。

---

## 3. `rebase` vs `merge` 怎么选？

**答要点：**

- **merge**：保留分支结构，历史更完整；容易出现 merge commit。
- **rebase**：把分支提交「挪到」新基线，历史更线性；但会**改写提交 SHA**（共享分支需谨慎）。
- 常见团队策略：个人分支可 rebase 保持线性；主分支合并使用 merge/squash 由团队约定决定。

---

## 4. 如何用 `git bisect` 定位引入 bug 的提交？

**答要点：**

1. 标记坏点/好点：`git bisect start` → `git bisect bad` → `git bisect good <good_sha>`  
2. Git 自动二分 checkout 到中间提交  
3. 跑测试（或最小复现）：通过则 `git bisect good`，失败则 `git bisect bad`  
4. 最终定位到首个引入 bug 的提交，`git bisect reset` 回到原分支

工程建议：用**可自动判定**的脚本（如 `mvn -q test`）作为 bisect 的“裁判”。  

---

## 5. PR / Code Review 流程的底线是什么？

**答要点：**

- **有明确的 Summary + Test Plan**（本仓库已补 PR 模板：`.github/PULL_REQUEST_TEMPLATE/pull_request_template.md`）。
- Review 聚焦：正确性、可读性、可测性、风险、回滚方案。
- 合并前：本地与 CI 通过（`mvn verify`），并且不把临时文件、日志、`target/` 提交进仓库。

