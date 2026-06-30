# Spring Cloud Gateway：微服务网关

> **定位**：微服务架构的「大门」，统一入口、路由转发、鉴权过滤、限流熔断。替代 Zuul 1.x，基于 WebFlux 异步非阻塞模型。
> **核心**：基于 Spring WebFlux（Netty），非阻塞 IO，性能远超 Zuul（Servlet 阻塞模型）。

---

## 一、为什么需要网关

### 没有网关的问题

```
客户端 → 服务A（IP:Port）
客户端 → 服务B（IP:Port）    ← 客户端知道所有服务地址
客户端 → 服务C（IP:Port）
客户端 → 服务D（IP:Port）

问题：
  1. 客户端耦合服务拓扑，服务上下线客户端要改
  2. 每个服务都要自己实现鉴权、限流、日志
  3. 跨域问题每个服务都要处理
  4. 暴露了内部服务地址，安全风险
```

### 有网关的架构

```
客户端 → Gateway（统一入口）→ 路由 → 服务A
                                → 服务B
                                → 服务C

网关统一处理：鉴权、限流、日志、跨域、协议转换
```

---

## 二、核心概念

### 三大组件

| 概念 | 作用 | 类比 |
|------|------|------|
| **Route**（路由） | 定义请求到哪个微服务 | 路由器规则 |
| **Predicate**（断言） | 匹配条件（路径、方法、Header） | 路由表的匹配规则 |
| **Filter**（过滤器） | 请求/响应处理（鉴权、限流、改 Header） | 中间件 |

### 路由模型

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: order-route                    # 路由ID（唯一标识）
          uri: lb://mall-order               # lb:// = 从注册中心找（负载均衡）
          predicates:                        # 匹配条件
            - Path=/api/orders/**            # 路径匹配
            - Method=GET,POST                # 方法匹配
          filters:                           # 过滤器
            - StripPrefix=1                  # 去掉第一层路径
            - AddRequestHeader=X-Source, gateway  # 加请求头
```

---

## 三、路由配置

### 断言工厂（Predicate Factories）

| 断言 | 说明 | 示例 |
|------|------|------|
| `Path` | 路径匹配 | `Path=/api/orders/**` |
| `Method` | HTTP 方法 | `Method=GET,POST` |
| `Header` | 请求头存在或值匹配 | `Header=X-Request-Id, \d+` |
| `Query` | 查询参数 | `Query=page` |
| `After/Before/Between` | 时间范围 | `After=2026-01-01T00:00:00` |
| `Weight` | 权重路由（灰度发布） | `Weight=group1, 8` |
| `RemoteAddr` | 来源 IP | `RemoteAddr=192.168.1.0/24` |

### 组合多个断言（AND 关系）

```yaml
predicates:
  - Path=/api/orders/**
  - Method=GET
  - Header=Authorization, Bearer .*
# 三个条件必须同时满足才匹配
```

---

## 四、过滤器

### 内置过滤器

| 过滤器 | 作用 | 示例 |
|--------|------|------|
| `StripPrefix` | 去掉 N 层路径前缀 | `StripPrefix=1`：`/api/orders/1` → `/orders/1` |
| `PrefixPath` | 添加路径前缀 | `PrefixPath=/api`：`/orders` → `/api/orders` |
| `AddRequestHeader` | 添加请求头 | `AddRequestHeader=X-Gateway, true` |
| `RemoveRequestHeader` | 删除请求头 | `RemoveRequestHeader=Cookie` |
| `AddResponseHeader` | 添加响应头 | `AddResponseHeader=X-Trace-Id, 123` |
| `RewritePath` | 重写路径 | `RewritePath=/api/(?<seg>.*), /${seg}` |
| `SetStatus` | 设置响应状态码 | `SetStatus=401` |
| `RequestRateLimiter` | 限流（基于 Redis） | 见下方限流章节 |

### GlobalFilter（全局过滤器）

自定义全局过滤器，所有路由都生效：

```java
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private static final Set<String> WHITE_LIST = Set.of(
        "/auth/login", "/auth/register"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        // 1. 白名单放行
        if (WHITE_LIST.stream().anyMatch(path::startsWith)) {
            return chain.filter(exchange);
        }

        // 2. 提取 Token
        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorizedResponse(exchange, "缺少 Token");
        }

        // 3. 校验 Token（JWT）
        String token = authHeader.substring(7);
        try {
            Claims claims = JwtUtils.parse(token);
            String userId = claims.getSubject();
            String roles = claims.get("roles", String.class);

            // 4. 将用户信息注入请求头，传给下游服务
            ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .header("X-User-Id", userId)
                .header("X-User-Roles", roles)
                .build();

            return chain.filter(exchange.mutate().request(mutatedRequest).build());
        } catch (Exception e) {
            return unauthorizedResponse(exchange, "Token 无效或已过期");
        }
    }

    @Override
    public int getOrder() {
        return 0; // 越小优先级越高，鉴权 Filter 最先执行
    }

    private Mono<Void> unauthorizedResponse(ServerWebExchange exchange, String msg) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"code\":401,\"message\":\"" + msg + "\"}";
        return response.writeWith(
            Mono.just(response.bufferFactory().wrap(body.getBytes()))
        );
    }
}
```

---

## 五、跨域配置

```yaml
spring:
  cloud:
    gateway:
      globalcors:
        cors-configurations:
          '[/**]':
            allowedOrigins: "http://localhost:3000"    # 前端地址
            allowedMethods: "*"
            allowedHeaders: "*"
            allowCredentials: true
            maxAge: 3600                               # 预检请求缓存（秒）
```

或在代码中配置：

```java
@Configuration
public class CorsConfig {
    @Bean
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOrigin("http://localhost:3000");
        config.addAllowedMethod("*");
        config.addAllowedHeader("*");
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsWebFilter(source);
    }
}
```

---

## 六、限流（RequestRateLimiter）

基于 Redis + 令牌桶算法：

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: order-route
          uri: lb://mall-order
          predicates:
            - Path=/api/orders/**
          filters:
            - name: RequestRateLimiter
              args:
                redis-rate-limiter.replenishRate: 10    # 每秒令牌数
                redis-rate-limiter.burstCapacity: 20    # 令牌桶容量（突发）
                redis-rate-limiter.requestedTokens: 1   # 每次请求消耗
                key-resolver: "#{@ipKeyResolver}"       # 限流维度
```

自定义限流 Key（按 IP / 用户 / 服务）：

```java
@Configuration
public class RateLimiterConfig {

    // 按 IP 限流
    @Bean
    public KeyResolver ipKeyResolver() {
        return exchange -> Mono.just(
            exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
        );
    }

    // 按用户 ID 限流
    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> Mono.just(
            exchange.getRequest().getHeaders().getFirst("X-User-Id")
        );
    }
}
```

---

## 七、与 Nacos 集成

```yaml
# bootstrap.yml
spring:
  application:
    name: mall-gateway
  cloud:
    nacos:
      discovery:
        server-addr: 127.0.0.1:8848
      config:
        server-addr: 127.0.0.1:8848
        file-extension: yaml

    gateway:
      discovery:
        locator:
          enabled: true                          # 自动从 Nacos 发现服务
          lower-case-service-id: true            # 服务名小写
      # 或手动配置路由（更精细控制）
      routes:
        - id: order-service
          uri: lb://mall-order                   # lb:// = Nacos 负载均衡
          predicates:
            - Path=/api/orders/**
```

---

## 八、日志与链路追踪

```java
@Component
public class AccessLogFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(AccessLogFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long startTime = System.currentTimeMillis();
        String path = exchange.getRequest().getURI().getPath();
        String method = exchange.getRequest().getMethod().name();

        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            long duration = System.currentTimeMillis() - startTime;
            int statusCode = exchange.getResponse().getStatusCode() != null
                ? exchange.getResponse().getStatusCode().value() : 0;
            log.info("{} {} {} {}ms", method, path, statusCode, duration);
        }));
    }

    @Override
    public int getOrder() {
        return -1; // 最先执行
    }
}
```

---

## 九、网关 vs 下游鉴权分工

| 职责 | 网关 | 下游服务 |
|------|------|---------|
| Token 校验 | ✅ 统一校验 | ❌ 不重复校验 |
| 用户身份 | 注入 Header（X-User-Id） | 从 Header 读取 |
| 细粒度权限 | ❌ 不做（太重） | ✅ 用 @PreAuthorize |
| 限流 | ✅ 接口级限流 | 可选 |
| 日志 | ✅ 访问日志 | ✅ 业务日志 |

---

## 十、面试高频题

### Q1：Gateway 和 Zuul 的区别？

| | Gateway | Zuul 1.x |
|---|---|---|
| 模型 | WebFlux（非阻塞） | Servlet（阻塞） |
| 性能 | 高（Netty） | 低（Tomcat） |
| 长连接 | ✅ WebSocket | ❌ |
| 限流 | ✅ 内置令牌桶 | ❌ 需自行实现 |

### Q2：`lb://` 是什么？

- `lb` = Load Balancer（负载均衡）
- `lb://mall-order`：从注册中心（Nacos）获取 mall-order 的所有实例，负载均衡选一个转发
- 对比 `http://localhost:8001`：直连固定地址，无负载均衡

### Q3：GlobalFilter 和 GatewayFilter 区别？

| | GlobalFilter | GatewayFilter |
|---|---|---|
| 作用范围 | 所有路由 | 指定路由 |
| 定义方式 | Java 代码（@Component） | YAML 配置或 Java |
| 优先级 | Ordered 接口控制 | Ordered 接口控制 |
| 典型用途 | 鉴权、日志、跨域 | 路径改写、加 Header |

### Q4：网关如何传递用户信息给下游？

1. 网关 Filter 解析 JWT → 提取 userId
2. 修改请求：`exchange.getRequest().mutate().header("X-User-Id", userId)`
3. 下游服务从 Header 读取：`request.getHeader("X-User-Id")`
4. 注意：网关必须清除客户端伪造的 X-User-Id，防止权限绕过

### Q5：网关本身挂了怎么办？

- **高可用部署**：多实例 + Nginx/SLB 负载均衡
- **健康检查**：Spring Boot Actuator `/actuator/health`
- **降级策略**：Nginx 配置 fallback 到静态页面或缓存

---

## 十一、常见坑

| 问题 | 原因 | 解决 |
|------|------|------|
| 路由不生效 | predicates 匹配不上 | 开启 debug 日志 `logging.level.org.springframework.cloud.gateway=DEBUG` |
| 404 | StripPrefix 层数不对 | 计算清楚前缀层数 |
| 跨域不生效 | 服务层也有 CORS 配置冲突 | 只在网关配，删除服务层的 CORS |
| 大文件上传失败 | 默认 256KB 限制 | `spring.codec.max-in-memory-size=10MB` |
| WebSocket 不通 | 没加 ws scheme | `predicates: - Path=/ws/**` 且不加 StripPrefix |
