package com.deepjava.rbac.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Cloud Gateway 启动类
 *
 * <h3>学习要点</h3>
 * <p><b>1. Gateway 基于 WebFlux（响应式编程）</b><br>
 * 与 Spring MVC（Servlet 阻塞 IO）不同，Gateway 使用 Netty + Reactor 非阻塞 IO。<br>
 * 因此不能引入 spring-boot-starter-web（会冲突），只能使用 spring-cloud-starter-gateway。</p>
 *
 * <p><b>2. Gateway 核心概念</b><br>
 * - Route（路由）：定义请求到哪个微服务，由 ID + URI + Predicate + Filter 组成<br>
 * - Predicate（断言）：匹配条件，如 Path=/api/v1/users/**<br>
 * - Filter（过滤器）：请求/响应处理，如添加 Header、限流、鉴权</p>
 *
 * <p><b>3. 本项目 Gateway 职责</b><br>
 * - JWT Token 校验（GlobalFilter）<br>
 * - 提取 userId 注入 X-User-Id Header（下游服务直接读取）<br>
 * - 路由分发：auth/** → auth-service, users/** → user-service<br>
 * - 跨域处理（CORS）</p>
 */
@SpringBootApplication
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
