---
description: Spring Boot 实战项目分层、事务与 Web 约定
globs: "projects/**/*.java"
alwaysApply: false
source: .cursor/rules/spring-boot-projects.mdc
---

# Spring Boot 项目约定

- Controller：负责参数校验、DTO 入参出参，不直接访问 Mapper。
- Service：承载业务规则与事务边界；`@Transactional` 放在服务层且范围尽量小。
- Repository/Mapper：只负责持久化与查询，不写业务分支。
- Web API 使用统一错误码和错误体；敏感接口考虑幂等、限流、审计日志。
- 配置与密钥走环境变量或配置中心，禁止硬编码密钥。
- 对时钟、外部客户端抽象接口，便于 Mockito 或 `@MockBean` 替换。
