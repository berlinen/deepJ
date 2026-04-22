# Spring Boot · 模块三：自动配置（面试）

来源：`learning/spring/TARGET.md` 模块三。

---

## 1. Spring Boot 自动配置原理？如何自定义 Starter？

**答要点：**

- `@SpringBootApplication` = `@Configuration` + `@ComponentScan` + `@EnableAutoConfiguration`。
- `@EnableAutoConfiguration` 通过选择器导入自动配置类（Boot 3.x：读取 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`）。
- 自动配置靠 `@ConditionalOnClass` / `@ConditionalOnMissingBean` / `@ConditionalOnProperty` 等条件决定是否生效。

**自定义 Starter（3 步）**：

1. 写自动配置类（`@AutoConfiguration` 或配置类 + 条件注解）  
2. 在 `META-INF/spring/...AutoConfiguration.imports` 声明自动配置类  
3. 打成 jar 引入到业务即可（必要时配合 `@ConfigurationProperties` 暴露配置）  

---

## 2. `@SpringBootApplication` 做了什么？

**答要点：**

- 配置类：允许声明 `@Bean`。
- 组件扫描：扫描当前包及子包的 `@Component` 等。
- 启用自动配置：按 classpath 与配置条件导入大量 auto-config。

---

## 3. 配置读取与优先级（概念题）

**答要点：**

- 支持多来源：配置文件、环境变量、命令行参数等；越“外部”的配置通常优先级更高。
- 面试可用一句话：**命令行 > 环境变量 > 配置文件**（再强调“以 Boot 官方优先级表为准”）。

---

## 4. 多环境 Profile 怎么做？怎么激活？

**答要点：**

- `application-{profile}.yml` + `spring.profiles.active`。
- 激活方式：配置文件、环境变量、启动参数 `--spring.profiles.active=prod`。

---

## 5. Actuator 是什么？生产该暴露哪些？

**答要点：**

- 提供健康检查、指标、环境信息等端点（`/actuator/health` / `/metrics` / `/info` 等）。
- 生产建议：按需开启、鉴权保护、避免暴露敏感信息（如 `/env` 等）。

