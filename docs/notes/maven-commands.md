# Java 学习工程（Maven 多模块）核心命令手册
> 适配 `deepJava` 工程结构（`learning/` + `projects/` 双模块），覆盖编译、测试、运行、依赖管理、打包等全场景，可直接复制使用。

## 一、基础通用命令（所有模块通用）
| 命令 | 作用 | 适用场景 |
|------|------|----------|
| `mvn -v` | 查看 Maven 版本 & JDK 关联信息 | 验证 Maven 安装/环境配置 |
| `mvn clean` | 清理编译产物（target 目录） | 编译报错、依赖更新后先清理 |
| `mvn compile` | 编译主代码（src/main/java） | 验证代码语法、依赖是否正常 |
| `mvn test-compile` | 编译测试代码（src/test/java） | 单独验证测试代码编译 |
| `mvn test` | 编译 + 运行所有单元测试 | 验证功能正确性（JUnit 5） |
| `mvn package` | 编译 + 测试 + 打包（生成 JAR/WAR） | 生成可运行/部署的包 |
| `mvn install` | 打包并安装到本地 Maven 仓库 | 多模块工程依赖本地模块时 |
| `mvn clean install` | 清理 + 编译 + 测试 + 打包 + 安装 | 完整构建工程（最常用） |

## 二、依赖管理专用命令
| 命令 | 作用 | 注意事项 |
|------|------|----------|
| `mvn dependency:tree` | 打印依赖树（查看依赖冲突/传递依赖） | 定位 `jar` 包版本冲突核心命令 |
| `mvn dependency:purge-local-repository` | 清空本地仓库中当前工程的依赖，重新下载 | 依赖下载损坏、版本不对时使用 |
| `mvn clean dependency:purge-local-repository compile` | 清理 + 清空坏依赖 + 重新下载 + 编译 | 解决「依赖找不到」「类无法解析」（如 ByteBuddy） |
| `mvn dependency:analyze` | 分析依赖：未使用的依赖/缺失的依赖 | 精简 pom.xml，移除无用依赖 |

## 三、多模块工程精准操作（核心）
### 1. 指定模块执行命令
```bash
# 语法：mvn [命令] -pl <模块名> [-am]
# -pl：指定模块（module path）
# -am：同时构建依赖的模块（可选）

# 示例1：只编译 jvm 模块
mvn compile -pl learning/jvm

# 示例2：只测试 concurrency 模块
mvn test -pl learning/concurrency

# 示例3：打包 rbac-system 项目，并构建其依赖的模块
mvn package -pl projects/rbac-system -am

# 示例4：清理并安装 foundation 模块到本地仓库
mvn clean install -pl learning/foundation