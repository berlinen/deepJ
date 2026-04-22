# 工程化 · 模块一：Maven 多模块（面试）

来源：`learning/engineering/TARGET.md` 模块一。

---

## 1. `dependencyManagement` 和 `dependencies` 的区别？

**答要点：**

- **`dependencyManagement`**：只做**版本与依赖坐标的集中管理**（BOM 思路），不代表一定引入；子模块声明同坐标时可**不写 version**。
- **`dependencies`**：声明即引入到当前模块（含传递依赖）。
- **最佳实践**：父 POM 统一版本（`dependencyManagement`），子模块只写 `groupId/artifactId/scope`，避免「版本散落」。

---

## 2. Maven 如何解决依赖冲突？

**答要点：**

- **最短路径优先**（nearest wins）：依赖树中离当前模块更近的版本生效。
- **同距离时声明顺序优先**：在 `pom.xml` 中先声明的依赖路径优先（可理解为「先到先得」）。
- **手段**：
  - `mvn dependency:tree` 定位冲突来源。
  - 父 POM 用 `dependencyManagement` **锁版本**。
  - 对不需要的传递依赖用 `<exclusions>` 排除。

---

## 3. `mvn package` 和 `mvn install` 的区别？

**答要点：**

- **`package`**：编译 + 测试 + 打包（产物在本模块 `target/`）。
- **`install`**：在 `package` 基础上，把产物安装到本机 `~/.m2/repository`，供其他模块/项目依赖。
- **多模块**：常用 `mvn -pl <module> -am install`，只构建指定模块及其依赖模块。

---

## 4. Snapshot 和 Release 的区别？

**答要点：**

- **SNAPSHOT**：开发中版本，可能随时变化；仓库会按策略更新（常见每天/每次构建检查）。
- **Release**：发布版，原则上不可变；依赖解析更稳定，可复现构建。
- **工程建议**：线上依赖尽量用 Release；SNAPSHOT 仅用于开发联调或内部迭代。

---

## 延伸（工程落地）

- **生命周期**：`validate → compile → test → package → verify → install → deploy`，CI 通常跑 **`verify`**。  
- **覆盖率**：仓库 `learning/pom.xml` 已在 `verify` 阶段接入 **JaCoCo 80% 阈值**。  
- **阿里编码规范**：P3C 官方实现是 **PMD 规则集**（非 Checkstyle），仓库已在 `verify` 阶段启用 `maven-pmd-plugin` + `com.alibaba.p3c:p3c-pmd`。  

