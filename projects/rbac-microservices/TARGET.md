# RBAC 微服务版 · 学习目标与进度

> 项目：`projects/rbac-microservices/`  
> 基线：从 `rbac-system` 单体项目拆分为微服务架构  
> 技术栈：Spring Boot 3.2.5 + Spring Cloud 2023.0.1 + Spring Cloud Alibaba 2023.0.1.2 + Redis + H2

---

## 学习目标

- [x] 理解微服务拆分原则（单一职责、独立部署、数据隔离）
- [x] 掌握 Spring Cloud Gateway（GlobalFilter、路由配置、WebFlux）
- [x] 掌握 JWT 网关集中校验 + Header 透传模式
- [x] 掌握 Maven 多模块项目结构（共享模块 rbac-common）
- [x] 掌握 Spring Cloud BOM 版本管理（Boot + Cloud + Alibaba）
- [ ] 掌握 Nacos 服务注册与发现（Docker 环境待搭建）
- [ ] 掌握 OpenFeign 声明式服务间调用
- [ ] 掌握 Spring Cloud Gateway 限流（RequestRateLimiter）

---

## 模块结构

| 模块 | 端口 | 说明 |
|------|------|------|
| `rbac-common` | - | 共享模块：Entity、DTO、ErrorCode、JwtUtils |
| `rbac-gateway` | 8080 | Spring Cloud Gateway：JWT 校验 + 路由转发 + Header 注入 |
| `auth-service` | 8081 | 认证服务：登录、刷新 Token、退出（Redis 双向索引） |
| `user-service` | 8082 | 用户服务：CRUD + 动态 RBAC + Redis 权限缓存 |

---

## 进度记录

- 2026-05-27：完成微服务拆分（Task 1-9）
  - 父 POM：Spring Boot 3.2.5 + Spring Cloud 2023.0.1 + Spring Cloud Alibaba 2023.0.1.2
  - rbac-common：共享 Entity/DTO/ErrorCode/JwtUtils（22 个源文件）
  - rbac-gateway：Spring Cloud Gateway + JwtAuthGlobalFilter（WebFlux 响应式）
  - auth-service：AuthController + AuthService + Redis Refresh Token 双向索引
  - user-service：UserController + RoleController + DynamicAuthorizationManager + UserContextFilter + Redis 权限缓存
  - 端到端测试：3 服务联动，Gateway → auth/user 全链路验证通过
  - 单元测试：21 项（Gateway 5 + Auth 7 + User 9），全部通过
  - Nacos：配置已预留，当前使用静态 URL 开发模式
  - 学习笔记：`docs/notes/spring/2026-05-27-rbac-microservices-learning.md`

---

## 常用命令

```bash
# 编译全部模块
cd projects && mvn clean compile -pl rbac-microservices/auth-service,rbac-microservices/user-service,rbac-microservices/rbac-gateway -am

# 运行测试
mvn test -pl rbac-microservices/auth-service,rbac-microservices/user-service,rbac-microservices/rbac-gateway -am

# 打包
mvn clean package -pl rbac-microservices/auth-service,rbac-microservices/user-service,rbac-microservices/rbac-gateway -am -DskipTests

# 启动服务（3 个终端）
java -jar rbac-microservices/auth-service/target/auth-service-1.0.0-SNAPSHOT.jar
java -jar rbac-microservices/user-service/target/user-service-1.0.0-SNAPSHOT.jar
java -jar rbac-microservices/rbac-gateway/target/rbac-gateway-1.0.0-SNAPSHOT.jar

# 端到端测试
curl -X POST http://localhost:8080/api/v1/auth/login -H "Content-Type: application/json" -d '{"username":"admin","password":"admin123"}'
curl http://localhost:8080/api/v1/users -H "Authorization: Bearer <token>"
```
