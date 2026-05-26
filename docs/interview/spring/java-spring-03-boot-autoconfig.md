# Spring Boot · 模块三：自动配置（面试）

来源：`learning/spring/TARGET.md` 模块三。

> **RBAC 项目关联**：`RbacSystemApplication` 类上的 `@SpringBootApplication` 就是自动配置的入口。
> 项目引入 `mybatis-plus-boot-starter` 后，MP 的 MybatisPlusAutoConfiguration 自动生效，
> 它注册了 `SqlSessionFactory`、`MybatisPlusInterceptor` 等 Bean。
> 你在 `MybatisPlusConfig` 中额外注册的插件，就是因为自动配置只注册基础组件，自定义插件需要手动追加。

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

---

## 6. 追问方向

- **如何排除不需要的自动配置**：`@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})` 或 `application.yml` 中 `spring.autoconfigure.exclude`
- **Starter 的命名规范**：官方 `spring-boot-starter-*`，第三方 `*-spring-boot-starter`（如 `mybatis-plus-boot-starter`）
- **条件注解组合**：`@ConditionalOnClass` + `@ConditionalOnMissingBean` 是最常见的组合，先判断classpath有没有，再判断用户是否自己定义了
- **自动配置的加载顺序**：`@AutoConfigureBefore` / `@AutoConfigureAfter` / `@AutoConfigureOrder` 控制优先级

> **面试加分回答**："RBAC 项目中引入 mybatis-plus-boot-starter 后，MP 自动配置生效。
> 如果我想替换默认的 SqlSessionFactory，可以用 @Primary 或 @ConditionalOnMissingBean 覆盖。
> 但一般不需要，因为 MP 的自动配置已经考虑了大多数场景。"

