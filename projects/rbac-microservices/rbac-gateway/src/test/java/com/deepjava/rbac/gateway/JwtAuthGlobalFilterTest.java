package com.deepjava.rbac.gateway;

import com.deepjava.rbac.gateway.filter.JwtAuthGlobalFilter;
import com.deepjava.rbac.security.JwtUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.impl.DefaultClaims;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * JwtAuthGlobalFilter 单元测试 — Gateway 层 JWT 校验逻辑
 *
 * <p>使用 MockServerHttpRequest + StepVerifier 测试响应式 Filter。<br>
 * 学习要点：WebFlux 测试模式</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("JwtAuthGlobalFilter 单元测试")
class JwtAuthGlobalFilterTest {

    @Mock private JwtUtils jwtUtils;
    @Mock private GatewayFilterChain chain;

    @InjectMocks private JwtAuthGlobalFilter filter;

    @Test
    @DisplayName("whitelist_login - 白名单路径直接放行，不校验 JWT")
    void whitelist_login() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/v1/auth/login").build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);
        when(chain.filter(any())).thenReturn(Mono.empty());

        Mono<Void> result = filter.filter(exchange, chain);

        StepVerifier.create(result).verifyComplete();
        verify(chain).filter(any());
        verifyNoInteractions(jwtUtils);
    }

    @Test
    @DisplayName("noToken - 缺少 Authorization Header，返回 401")
    void noToken() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/users").build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        Mono<Void> result = filter.filter(exchange, chain);

        StepVerifier.create(result).verifyComplete();
        // 验证没有继续 filter chain
        verify(chain, never()).filter(any());
    }

    @Test
    @DisplayName("invalidToken - Token 无效，返回 401")
    void invalidToken() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid_token")
                .build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        when(jwtUtils.validateToken("invalid_token")).thenReturn(false);

        Mono<Void> result = filter.filter(exchange, chain);

        StepVerifier.create(result).verifyComplete();
        verify(chain, never()).filter(any());
    }

    @Test
    @DisplayName("validToken - Token 有效，注入 X-User-Id Header 并放行")
    void validToken() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer valid_token")
                .build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        when(jwtUtils.validateToken("valid_token")).thenReturn(true);

        // 构建 mock Claims
        Claims claims = new DefaultClaims(Map.of(
                "sub", "1",
                "username", "admin"
        ));
        when(jwtUtils.parseToken("valid_token")).thenReturn(claims);

        // Mock chain.filter 来捕获传入的 exchange
        when(chain.filter(any())).thenAnswer(invocation -> {
            ServerWebExchange mutatedExchange = invocation.getArgument(0);
            ServerHttpRequest mutatedRequest = mutatedExchange.getRequest();
            // 验证 X-User-Id Header 已注入
            assert mutatedRequest.getHeaders().getFirst("X-User-Id").equals("1");
            assert mutatedRequest.getHeaders().getFirst("X-Username").equals("admin");
            return Mono.empty();
        });

        Mono<Void> result = filter.filter(exchange, chain);

        StepVerifier.create(result).verifyComplete();
        verify(chain).filter(any());
    }

    @Test
    @DisplayName("order - 过滤器优先级为 -100（最高优先级）")
    void order() {
        assert filter.getOrder() == -100;
    }
}
