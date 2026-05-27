package com.deepjava.rbac.gateway.filter;

import com.deepjava.rbac.security.JwtUtils;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * JWT 认证全局过滤器 — Gateway 层统一校验 Token，注入用户信息到 Header
 *
 * <h3>学习要点</h3>
 * <p><b>1. GlobalFilter vs GatewayFilter</b><br>
 * - GlobalFilter：对所有路由生效，适合全局鉴权、日志、限流<br>
 * - GatewayFilter：只对特定路由生效，适合某个服务的定制逻辑<br>
 * 本项目 JWT 校验对所有请求生效，所以用 GlobalFilter。</p>
 *
 * <p><b>2. WebFlux 响应式编程</b><br>
 * Gateway 基于 WebFlux，不是 Servlet。不能用 HttpServletRequest。<br>
 * 请求对象是 ServerHttpRequest，响应是 ServerHttpResponse。<br>
 * 返回值是 Mono&lt;Void&gt;（异步非阻塞），不是同步的 void。</p>
 *
 * <p><b>3. Header 透传模式</b><br>
 * Gateway 校验 JWT 后，把 userId 放入 X-User-Id Header 传给下游服务。<br>
 * 下游服务直接读 Header，不需要再校验 JWT。<br>
 * 优势：下游服务无需引入 JWT 依赖，简化架构。<br>
 * 注意：内部服务间调用需要防止绕过 Gateway 直接访问（生产环境需配网络策略）。</p>
 *
 * <p><b>4. Ordered 接口</b><br>
 * getOrder() 返回越小越先执行。JWT 校验设为最高优先级（-100），<br>
 * 确保其他 Filter（如日志、限流）执行时已经有用户信息。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {

    private final JwtUtils jwtUtils;

    /** 白名单路径 — 不需要 JWT 校验 */
    private static final String[] WHITELIST = {
            "/api/v1/auth/login",
            "/api/v1/auth/refresh"
    };

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();

        // 1. 白名单路径直接放行（登录、刷新 Token）
        for (String whitePath : WHITELIST) {
            if (path.startsWith(whitePath)) {
                return chain.filter(exchange);
            }
        }

        // 2. 从 Authorization Header 提取 Token
        String token = resolveToken(request);
        if (token == null) {
            log.warn("缺少 Authorization Header: {}", path);
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        // 3. 校验 Token
        if (!jwtUtils.validateToken(token)) {
            log.warn("Token 无效或过期: {}", path);
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        // 4. 解析 Token，提取 userId 和 username
        Claims claims = jwtUtils.parseToken(token);
        String userId = claims.getSubject();
        String username = claims.get("username", String.class);

        // 5. 注入 X-User-Id 和 X-Username 到请求 Header（传给下游服务）
        ServerHttpRequest mutatedRequest = request.mutate()
                .header("X-User-Id", userId)
                .header("X-Username", username)
                .build();

        log.debug("Gateway JWT 校验通过: path={}, userId={}, username={}", path, userId, username);

        // 6. 用 mutated 请求继续 Filter 链
        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    /**
     * 从请求头提取 Bearer Token
     */
    private String resolveToken(ServerHttpRequest request) {
        String bearer = request.getHeaders().getFirst("Authorization");
        if (bearer != null && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }
        return null;
    }

    /**
     * 过滤器优先级：最高优先级，确保 JWT 校验最先执行
     */
    @Override
    public int getOrder() {
        return -100;
    }
}
