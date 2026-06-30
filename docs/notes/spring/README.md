# 学习笔记 · Spring 全家桶（阶段七）

记录 `learning/spring` 与 `projects/rbac-system` 练习中的复现步骤、调试截图要点与踩坑。

建议命名：`yyyy-mm-dd-主题.md`。

## 索引

| 笔记 | 说明 |
|------|------|
| [2026-04-22-spring-module-bootstrap.md](./2026-04-22-spring-module-bootstrap.md) | 启动：四周节奏、产出路径、自测清单 |
| [2026-04-22-spring-TARGET-学习摘要.md](./2026-04-22-spring-TARGET-学习摘要.md) | **基于 TARGET 的一页总览**：六模块目标、实战、面试与产出映射 |
| [2026-05-20-security-jwt-learning.md](./2026-05-20-security-jwt-learning.md) | 模块五：Spring Security + JWT 认证链路最小闭环 |
| [2026-05-20-security-jwt-code-reading-guide.md](./2026-05-20-security-jwt-code-reading-guide.md) | 模块五：Security/JWT 代码阅读顺序、调试路径、练习与面试讲法 |
| [2026-05-25-mybatis-plus-learning.md](./2026-05-25-mybatis-plus-learning.md) | 模块六：MyBatis-Plus 持久层效率提升（BaseMapper、Wrapper、分页、逻辑删除、乐观锁、审计填充） |
| [2026-05-25-rbac-init-learning.md](./2026-05-25-rbac-init-learning.md) | RBAC 项目：项目初始化 + 数据库设计 + 统一基础设施（模块一 & 二） |
| [2026-05-25-rbac-jwt-auth-rbac-learning.md](./2026-05-25-rbac-jwt-auth-rbac-learning.md) | RBAC 项目：JWT 认证 + 动态 RBAC 鉴权 + RESTful API + AOP 日志（模块三 ~ 五） |
| [2026-05-25-rbac-testing-optimization.md](./2026-05-25-rbac-testing-optimization.md) | RBAC 项目：测试与优化（Service 单元测试 + 权限热更新 + 操作日志验证，105 项测试） |
| [2026-05-26-rbac-redis-integration.md](./2026-05-26-rbac-redis-integration.md) | RBAC 项目：Redis 缓存集成（RedisTemplate 序列化、Cache Aside、双向索引、Key 设计、穿透/击穿/雪崩） |
| [2026-05-27-rbac-microservices-learning.md](./2026-05-27-rbac-microservices-learning.md) | RBAC 项目：微服务架构拆分（Spring Cloud Gateway + Auth/User 服务拆分 + Header 透传 + Nacos 预留） |
| [2026-05-25-rbac-code-reading-and-learning-guide.md](./2026-05-25-rbac-code-reading-and-learning-guide.md) | RBAC 代码阅读指南 + Spring 学习内容总结（知识点↔代码映射） |
| [2026-06-01-rbac-mybatis-mapper-learning.md](./2026-06-01-rbac-mybatis-mapper-learning.md) | RBAC 第 3 步：MP 插件链 + 审计自动填充 + Redis 序列化 + Mapper 层（BaseMapper + RBAC 多表联查） |
| [2026-06-01-rbac-security-jwt-learning.md](./2026-06-01-rbac-security-jwt-learning.md) | RBAC 第 4 步：SecurityConfig + JWT 双 Token + Filter 链路 + 401/403 处理 + 动态 RBAC 鉴权 |
| [2026-06-01-rbac-service-api-aop-learning.md](./2026-06-01-rbac-service-api-aop-learning.md) | RBAC 第 5 步：DTO/VO 分层 + Service 事务 + RESTful API + AOP 操作日志 |
| [2026-06-01-rbac-testing-optimization-learning.md](./2026-06-01-rbac-testing-optimization-learning.md) | RBAC 第 6 步：单元测试(Mockito) + 集成测试(MockMvc) + 动态 RBAC + 权限热更新 + AOP 日志验证 |
| [2026-06-01-rbac-one-page-summary.md](./2026-06-01-rbac-one-page-summary.md) | RBAC 一页纸总览（面试速查）：请求全链路 / 6 层速查 / JWT 双 Token / 缓存策略 / Top 10 面试题 |
| [2026-06-01-nacos-learning.md](./2026-06-01-nacos-learning.md) | Nacos：注册中心 + 配置中心（临时/持久实例、Namespace 隔离、动态刷新、2.x gRPC 架构、面试题） |
| [2026-06-01-gateway-learning.md](./2026-06-01-gateway-learning.md) | Spring Cloud Gateway：路由/断言/过滤器、全局鉴权 Filter、跨域、限流、Nacos 集成、面试题 |

## 关联

- 目标与计划：`learning/spring/TARGET.md`
- 面试问答：`docs/interview/spring/README.md`
- 项目主线：`projects/rbac-system/TARGET.md`
