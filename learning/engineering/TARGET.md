# 阶段六：工程化 — 学习目标与计划

> **定位**：工程化是团队协作的基础。Maven 多模块、Git 规范、CI/CD 是大厂标配，不懂就是门槛。
> **预计周期**：1 周（每日 4 小时）
> **对应项目**：所有项目的构建与发布流程

---

## 总体目标

完成本阶段后，你必须能做到：
- 独立搭建 Maven 多模块工程，管理依赖版本
- 规范使用 Git（分支策略、commit 规范、PR 流程）
- 用 GitHub Actions 搭建 CI/CD 流水线
- 理解语义化版本、包发布流程

---

## 模块一：Maven 多模块（第 1-3 天）

### 必须掌握
- **POM 继承体系**：父 POM `<dependencyManagement>` 统一版本，子模块按需引入
- **多模块结构**：`<modules>` 声明，`<parent>` 引用，模块间依赖
- **Maven 生命周期**：`validate → compile → test → package → verify → install → deploy`
- **Maven 插件**：
  - `maven-compiler-plugin`：指定 Java 版本
  - `maven-surefire-plugin`：运行单元测试
  - `maven-failsafe-plugin`：运行集成测试
  - `maven-shade-plugin`：打包含依赖的 fat jar
  - `spring-boot-maven-plugin`：Spring Boot 打包
- **依赖范围**：`compile`、`provided`、`runtime`、`test`、`system`
- **依赖冲突解决**：最短路径优先、声明顺序优先，`<exclusion>` 排除

### 实战任务
```xml
<!-- 任务 1：完善 deepJava/learning 的父 POM -->
<!-- 统一管理所有依赖版本，子模块无需写版本号 -->
<!-- 配置 Jacoco 代码覆盖率插件，要求 80% 覆盖率 -->
<!-- 配置 Checkstyle 阿里巴巴 Java 编码规范 -->

<!-- 任务 2：为 rbac-system 配置多环境 Profile -->
<!-- dev：H2 内存数据库，快速开发 -->
<!-- test：测试数据库 -->
<!-- prod：生产数据库，关闭 debug 日志 -->
<!-- mvn test -P dev 切换环境 -->
```

```bash
# 常用 Maven 命令（必须全部会用）
mvn clean install -DskipTests      # 跳过测试快速构建
mvn test -pl foundation            # 只测试指定模块
mvn dependency:tree                # 查看依赖树
mvn dependency:analyze             # 分析未使用依赖
mvn versions:display-dependency-updates  # 检查依赖更新
```

### 面试题
1. Maven 的 `dependencyManagement` 和 `dependencies` 的区别？
2. Maven 如何解决依赖冲突？
3. `mvn package` 和 `mvn install` 的区别？
4. Maven 的 Snapshot 版本和 Release 版本有什么区别？

---

## 模块二：Git 规范与工作流（第 4-5 天）

### 必须掌握
- **分支策略（Git Flow）**：
  - `main`：生产代码，只接受 release 和 hotfix 合并
  - `develop`：开发主线，feature 分支基于此创建
  - `feature/xxx`：功能开发，完成后 PR 到 develop
  - `release/x.x.x`：发布准备，测试修复
  - `hotfix/xxx`：生产紧急修复
- **Commit 规范（Conventional Commits）**：
  ```
  feat: 新功能
  fix: bug 修复
  refactor: 重构（不改功能）
  test: 测试
  docs: 文档
  chore: 构建/工具变更
  perf: 性能优化
  ```
- **Code Review 流程**：PR 模板、Review 标准、评论规范
- **常用 Git 操作**：
  - `git rebase`（保持线性历史）vs `git merge`（保留分支历史）
  - `git cherry-pick`：摘取特定提交
  - `git bisect`：二分查找引入 bug 的提交
  - `git stash`：暂存工作区变更
  - `git reflog`：恢复误删的提交

### 实战任务
```bash
# 任务 1：为 deepJava 项目完善 .gitignore
# 忽略：target/、*.class、*.iml、.idea/、.DS_Store

# 任务 2：配置 commitlint + husky
# 提交前自动校验 commit message 格式
# 提交前运行 mvn test（快速测试）

# 任务 3：用 git bisect 模拟查找 bug 引入的提交
# 在 foundation 模块制造一个 bug，制造 10 次提交
# 用 git bisect good/bad 二分定位
```

---

## 模块三：GitHub Actions CI/CD（第 6-7 天）

### 必须掌握
- **Workflow 基础**：`trigger`（push/PR）、`jobs`、`steps`、`uses`
- **Java 项目 CI 流水线**：
  1. checkout 代码
  2. 设置 JDK 21
  3. Maven 缓存（加速构建）
  4. `mvn verify`（编译 + 测试 + 覆盖率）
  5. 上传测试报告
- **CD 流水线**：构建 Docker 镜像 → 推送到镜像仓库 → 部署到服务器

### 实战任务
```yaml
# 任务：为 learning 模块创建 GitHub Actions CI
# .github/workflows/learning-ci.yml
name: Learning CI
on:
  push:
    paths: ['learning/**']
  pull_request:
    paths: ['learning/**']
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: maven
      - run: cd learning && mvn verify
      - uses: actions/upload-artifact@v4
        with:
          name: test-reports
          path: learning/*/target/surefire-reports/
```

---

## 完成标准（自测 Checklist）

- [ ] Maven 父 POM 配置完善，Jacoco 覆盖率报告可生成
- [ ] `.gitignore` 完整，无多余文件被跟踪
- [ ] commitlint + husky 配置完成，非规范提交被拦截
- [ ] GitHub Actions CI 流水线可运行，测试结果可查看
- [ ] 能不看资料回答本阶段所有面试题
