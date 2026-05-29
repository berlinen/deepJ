# RBAC 项目 · 模块八：微服务架构拆分实战

> 日期：2026-05-27  
> 项目：`projects/rbac-microservices`  
> 目标：将 RBAC 单体项目拆分为微服务架构（Gateway + Auth + User + Nacos + Redis）

---

## 一、架构变更

```
单体架构 (rbac-system)                       微服务架构 (rbac-microservices)
┌─────────────────────┐                    ┌─────────────────┐
│  Spring Boot :8080  │                    │  Gateway :8080  │ (WebFlux)
│  ┌───────────────┐  │     Client         │  JWT GlobalFilter│
│  │ JwtFilter     │  │  ──────────►       │  Header 注入     │
│  │ SecurityConfig│  │                    └────────┬────────┘
│  │ DynamicAuth   │  │                             │
│  ├───────────────┤  │                    ┌────────┴────────┐
│  │ AuthController│  │                    │                 │
│  │ UserController│  │              ┌─────┴─────┐   ┌──────┴──────┐
│  │ RoleController│  │              │ Auth :8081│   │ User :8082  │
│  ├───────────────┤  │              │ 登录/登出  │   │ CRUD/权限    │
│  │ AuthService   │  │              │ Redis RT  │   │ Redis 缓存   │
│  │ UserService   │  │              └───────────┘   │ DynamicAuth │
│  │ RoleService   │  │                              └─────────────┘
│  │ PermCache     │  │
│  ├───────────────┤  │
│  │ H2 + Redis    │  │
│  └───────────────┘  │
└─────────────────────┘
```

## 二、核心知识点

### 1. Spring Cloud Gateway（API 网关）

**为什么需要网关？**
- 统一入口：客户端只需知道网关地址，无需感知后端有多少个服务
- 认证卸载：JWT 校验集中在网关，下游服务不需要重复校验
- 路由转发：根据 URL 路径将请求分发到不同的微服务
- 横切关注点：限流、日志、CORS 等统一在网关处理

**Gateway vs Zuul：**
| 特性 | Spring Cloud Gateway | Netflix Zuul 1.x |
|------|---------------------|-------------------|
| 模型 | 响应式 (WebFlux) | 阻塞 Servlet |
| 性能 | 高 (非阻塞 IO) | 低 (线程阻塞) |
| WebSocket | 原生支持 | 不支持 |
| 社区 | Spring 官方维护 | Netflix 已停止维护 |

**GlobalFilter 实现 JWT 校验：**
```java
// 核心逻辑：校验 JWT → 提取 userId → 注入 X-User-Id Header
@Override
public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
    // 1. 白名单直接放行
    // 2. 提取 Bearer Token
    // 3. jwtUtils.validateToken(token) → 无效返回 401
    // 4. jwtUtils.parseToken(token) → 提取 Claims
    // 5. request.mutate().header("X-User-Id", userId).build()
    // 6. chain.filter(mutatedExchange)
}
```

### 2. Header 透传模式（信任边界）

**问题：** 微服务中如何传递用户身份？

| 方式 | 优点 | 缺点 | 适用场景 |
|------|------|------|---------|
| Header 透传 (本项目) | 简单高效 | 需防绕过 | 内网隔离环境 |
| 服务间 JWT | 安全 | 每个服务都需验签 | 安全要求高 |
| OAuth2 Introspection | 标准 | 性能差 | 开放平台 |

**本项目实现：**
```
Gateway → 校验 JWT → 注入 X-User-Id + X-Username Header
         ↓
user-service → UserContextFilter 读取 Header → 注入 SecurityContext
         ↓
DynamicAuthorizationManager → 从 SecurityContext 获取 userId → 权限校验
```

**安全保障：**
- 网络层：user-service 不对外暴露，只允许 Gateway 访问
- 生产环境：用服务网格 (Istio) mTLS 保证服务间通信安全

### 3. 共享模块 (rbac-common)

**为什么需要共享模块？**
- Entity、DTO、ErrorCode 等在多个服务中复用
- 避免代码复制粘贴，修改一处即可全部生效
- 非 Spring Boot Application（不包含 main 方法）

**Maven 多模块结构：**
```xml
<!-- 父 POM 的 dependencyManagement 统一管理版本 -->
<dependency>
    <groupId>com.deepjava</groupId>
    <artifactId>rbac-common</artifactId>
    <version>${project.version}</version>
</dependency>
```

### 4. Nacos 服务注册与发现（预留）

**Nacos 的作用：**
- 服务注册：auth-service、user-service 启动时自动注册到 Nacos
- 服务发现：Gateway 通过 `lb://auth-service` 自动找到服务实例
- 配置中心：各服务的配置集中管理（开发/测试/生产环境切换）

**开发模式 vs 生产模式：**
- 开发：静态 URL (`http://localhost:8081`)，无需 Nacos
- 生产：`lb://auth-service`，通过 Nacos 负载均衡

### 5. Spring Cloud BOM 版本管理

```xml
<!-- 三大 BOM 统一管理版本 -->
<dependencyManagement>
    spring-boot-dependencies:3.2.5        <!-- Spring Boot 组件 -->
    spring-cloud-dependencies:2023.0.1    <!-- Gateway, OpenFeign -->
    spring-cloud-alibaba-dependencies:2023.0.1.2  <!-- Nacos, Sentinel -->
</dependencyManagement>
```

**版本兼容性：** Spring Boot 3.2.x 必须搭配 Spring Cloud 2023.0.x 和 Spring Cloud Alibaba 2023.0.x。版本不兼容会导致启动失败。

## 三、代码路径表

| 文件 | 说明 |
|------|------|
| `rbac-gateway/filter/JwtAuthGlobalFilter.java` | Gateway JWT 校验 + Header 注入 |
| `rbac-gateway/config/RouteConfig` | 路由配置 (application.yml) |
| `auth-service/service/AuthService.java` | 登录/刷新/退出 (Redis 双向索引) |
| `user-service/security/UserContextFilter.java` | Header → SecurityContext |
| `user-service/security/DynamicAuthorizationManager.java` | 动态 RBAC 鉴权 |
| `user-service/config/SecurityConfig.java` | 简化版 (信任 Gateway) |

## 四、面试题

### Q1: 微服务拆分的原则是什么？
**答：** 单一职责、独立部署、数据隔离、松耦合。本项目按业务域拆分：认证 (auth) + 用户管理 (user)。

**追问：** 拆得太细会怎样？→ 运维复杂度增加、服务间通信开销大、分布式事务难处理。

### Q2: Gateway 和 Nginx 有什么区别？
**答：** Nginx 是反向代理/负载均衡器（C 语言），Gateway 是应用层网关（Java）。Gateway 可以做业务逻辑（JWT 校验、限流），Nginx 更适合静态资源和 L4/L7 负载均衡。生产环境通常 Nginx 在前，Gateway 在后。

### Q3: 如果 Gateway 挂了怎么办？
**答：** 高可用部署（多实例 + 负载均衡），降级策略（关键服务保留认证能力），监控告警（健康检查 + 自动扩容）。

### Q4: Header 透传的安全性如何保证？
**答：** 内网隔离 + 服务网格 mTLS + 签名校验。不能让用户直接访问下游服务（绕过 Gateway）。

### Q5: Spring Cloud Gateway 的 GlobalFilter 和 GatewayFilter 的区别？
**答：** GlobalFilter 对所有路由生效（全局鉴权、日志），GatewayFilter 只对特定路由生效（定制逻辑）。

### Q6: 微服务间通信为什么用 REST 而不是 RPC？
**答：** REST 更简单、跨语言、调试方便。RPC（如 Dubbo/gRPC）性能更好但复杂度高。本项目服务间通信少，REST 足够。

### Q7: 为什么 auth-service 和 user-service 各自用独立的 H2 数据库？
**答：** 微服务数据隔离原则：每个服务拥有自己的数据库。避免服务间直接访问对方的表。如果需要跨服务查数据，通过 API 调用或事件驱动。

### Q8: 版本 BOM 不兼容会怎样？
**答：** 启动报错（ClassNotFoundException、NoSuchMethodError）。Spring Boot 3.x 必须搭配 Spring Cloud 2023.x。查看官方兼容性矩阵。

## 五、练习题

1. **启用 Nacos：** 安装 Docker → 启动 Nacos → 修改配置启用 `lb://` → 验证服务注册
2. **添加限流：** 在 Gateway 添加 RequestRateLimiter 限流 Filter
3. **添加 OpenFeign：** auth-service 调用 user-service 查询用户是否存在
4. **添加链路追踪：** 集成 Micrometer Tracing，追踪请求在多个服务间的流转
