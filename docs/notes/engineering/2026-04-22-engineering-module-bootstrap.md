# 工程化阶段启动笔记（2026-04-22）

对照：`learning/engineering/TARGET.md`。

---

## 1. 阶段目标（1 周 · 约每日 4h）

- 能维护 Maven 多模块：父 POM 统一版本、生命周期、常见插件、冲突定位。  
- 能按团队规范使用 Git：分支策略、Conventional Commits、PR/Review、bisect。  
- 能写出一条可用的 GitHub Actions CI：JDK 21 + Maven cache + `mvn verify` + 上传报告。  
- 了解 SemVer 与发布流程（版本号变化表达什么）。  

---

## 2. 模块与学习顺序

| 约第几天 | 模块 | 产出 |
|----------|------|------|
| 1–3 | Maven 多模块 | 父 POM（JaCoCo 80% + P3C/PMD）、常用命令表、面试 `java-engineering-01-*` |
| 4–5 | Git 工作流 | `.gitignore`、PR 模板、commit 规范与 bisect 演练、面试 `java-engineering-02-*` |
| 6–7 | GitHub Actions | `.github/workflows/learning-ci.yml`、CI 报告上传、面试 `java-engineering-03-*` |

---

## 3. 本地建议动作（今天就能做）

- 先把 `docs/notes/maven-commands.md` 的命令跑一遍：`mvn -q -pl learning/foundation -am test`。  
- 看一次依赖树：`mvn -q -pl learning/jvm -am dependency:tree`（感受冲突定位路径）。  
- 打开 GitHub Actions workflow：`.github/workflows/learning-ci.yml`，确认与你本地命令一致。  

---

## 4. 自测 Checklist（摘自 TARGET）

- [ ] `learning/pom.xml` 覆盖率门禁可生成/可失败（JaCoCo ≥ 80%）  
- [ ] `.gitignore` 完整（不忽略 `.github/`）  
- [ ] commitlint + husky（后续补齐，先按规范手动练）  
- [ ] CI 流水线可运行，测试与报告可查看  
- [ ] 能闭卷回答 `docs/interview/engineering` 中面试题  

