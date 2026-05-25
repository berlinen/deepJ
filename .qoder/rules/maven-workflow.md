---
description: Maven 常用命令、多模块与本地验证节奏
globs: "**/pom.xml"
alwaysApply: false
source: .cursor/rules/maven-workflow.mdc
---

# Maven 工作流

- 单模块测试：`mvn -pl <module> -am clean test`
- 单测方法：`mvn -Dtest=ClassName#methodName test`
- 跳过测试仅在必要时使用：`mvn -DskipTests`，交付前仍须跑通测试。
- 改子模块前先确认父 POM 与依赖版本管理；避免在子模块重复声明已由 BOM 管理的版本。
- 提交前至少执行 compile + test；本地失败先修复再交付。
- 本仓库默认 JDK 21。
