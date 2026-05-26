package com.deepjava.rbacsystem.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * JWT 认证过滤器 — 拦截每个请求，解析 Token，注入 SecurityContext
 *
 * <h3>学习要点</h3>
 * <p><b>1. 为什么继承 OncePerRequestFilter？</b><br>
 * Spring 的 Filter 可能被转发/包含多次调用。OncePerRequestFilter 保证每个请求只执行一次。<br>
 * 面试追问：和 GenericFilterBean 的区别？→ OncePerRequestFilter 在 forward/include 场景下只执行一次。</p>
 *
 * <p><b>2. Token 解析流程</b><br>
 * 1. 从 Authorization Header 取 "Bearer xxxxx"<br>
 * 2. validateToken 验证签名和有效期<br>
 * 3. parseToken 提取 Claims（userId, username, roles）<br>
 * 4. 构建 UsernamePasswordAuthenticationToken 放入 SecurityContext<br>
 * 5. 放行请求，后续 Controller 可通过 @AuthenticationPrincipal 获取用户信息</p>
 *
 * <p><b>3. 为什么不查数据库验证用户？</b><br>
 * JWT 自包含用户信息，解析 Token 即可知道"谁"和"有什么权限"，无需查 DB。<br>
 * 优势：减少 DB 压力。代价：Token 签发后权限变更不会立即生效（需要等 Token 过期或刷新）。</p>
 *
 * <p><b>4. SecurityContext 的线程安全</b><br>
 * SecurityContextHolder 默认 MODE_THREADLOCAL，每个线程有独立的 SecurityContext。<br>
 * 异步场景下需要 MODE_INHERITABLETHREADLOCAL 或 TaskDecorator 传递。<br>
 * 面试追问：为什么不在 Filter 里用 @Autowired？→ Filter 在 Spring Security 链中，
 * 早于 Spring MVC，但 @Component 注册的 Filter 可以用构造器注入。</p>
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);

        if (StringUtils.hasText(token) && jwtUtils.validateToken(token)) {
            Claims claims = jwtUtils.parseToken(token);
            Long userId = Long.valueOf(claims.getSubject());
            String username = claims.get("username", String.class);

            // 从 Token 中提取角色列表，构建 Spring Security 的权限集合
            @SuppressWarnings("unchecked")
            List<String> roles = claims.get("roles", List.class);
            List<SimpleGrantedAuthority> authorities = roles.stream()
                    .map(SimpleGrantedAuthority::new)
                    .collect(Collectors.toList());

            // 构建认证对象：principal=userId, credentials=null, authorities=角色列表
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(userId, null, authorities);
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            // 注入 SecurityContext，后续 @PreAuthorize 等可直接使用
            SecurityContextHolder.getContext().setAuthentication(auth);
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 从请求头提取 Token
     * <p>格式：Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...<br>
     * "Bearer " 前缀是 OAuth2 规范，后面是 JWT 字符串。<br>
     * 面试追问：为什么用 Bearer 而不是 Basic？→ Basic 是用户名密码编码，
     * Bearer 是"持有者即有效"，适合 Token 场景。</p>
     */
    private String resolveToken(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");
        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }
        return null;
    }
}
