package com.deepjava.rbac.user.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * 用户上下文过滤器 — 从 Gateway 传递的 Header 中提取用户信息，注入 SecurityContext
 *
 * <h3>学习要点：微服务中的认证传递</h3>
 *
 * <p><b>1. 为什么需要 UserContextFilter？</b><br>
 * 在单体架构中，JwtAuthenticationFilter 直接解析 JWT Token 获取用户信息。<br>
 * 在微服务架构中，JWT 校验由 Gateway 集中处理：<br>
 * - Gateway 的 JwtAuthGlobalFilter 校验 JWT → 提取 userId → 注入 X-User-Id Header<br>
 * - 下游服务（user-service）只需从 Header 读取 X-User-Id，无需重复解析 JWT<br>
 * 这种模式叫做 <b>"Header 透传"</b> 或 <b>"信任边界"</b> 模式。</p>
 *
 * <p><b>2. 安全性保障</b><br>
 * 问题：如果绕过 Gateway 直接访问 user-service，Header 可以被伪造。<br>
 * 解决方案：<br>
 * - 网络层：user-service 不对外暴露端口，只允许 Gateway 通过内网访问<br>
 * - 应用层：校验 Gateway 传递的签名 Header（如 HMAC）<br>
 * - 生产环境通常用内网隔离 + 服务网格（Istio）保证服务间通信安全</p>
 *
 * <p><b>3. 与单体 JwtAuthenticationFilter 的对比</b><br>
 * <pre>
 * 单体：Request → JwtFilter（解析JWT → 查DB → 构建Authentication）→ SecurityContext
 * 微服务：Request → Gateway（解析JWT → 注入Header）→ UserContextFilter（读Header → 构建Authentication）→ SecurityContext
 * </pre>
 * </p>
 *
 * <p><b>4. 面试追问：微服务中如何传递用户身份？</b><br>
 * - 方式一：Header 透传（本项目）— Gateway 解析 JWT 后将 userId/userName 放入 Header<br>
 * - 方式二：服务间 JWT — 每个服务都能验证 JWT（共享 secret 或公钥）<br>
 * - 方式三：OAuth2 Token Introspection — 每个服务调用认证服务验证 Token<br>
 * 企业常用方式一（简单高效），配合内网隔离保证安全。</p>
 */
@Slf4j
@Component
public class UserContextFilter extends OncePerRequestFilter {

    /** Gateway 传递的用户 ID Header（由 Gateway JwtAuthGlobalFilter 注入） */
    private static final String HEADER_USER_ID = "X-User-Id";

    /** Gateway 传递的用户名 Header */
    private static final String HEADER_USERNAME = "X-Username";

    /** Gateway 传递的角色列表 Header（逗号分隔） */
    private static final String HEADER_ROLES = "X-Roles";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        // 从 Gateway 传递的 Header 中提取用户信息
        String userIdStr = request.getHeader(HEADER_USER_ID);
        String username = request.getHeader(HEADER_USERNAME);
        String roles = request.getHeader(HEADER_ROLES);

        if (userIdStr != null && !userIdStr.isBlank()) {
            try {
                Long userId = Long.parseLong(userIdStr);

                // 构建 Authentication 对象
                // principal = userId（与 DynamicAuthorizationManager 的取值方式一致）
                // credentials = null（微服务中不在下游传递凭证）
                var authorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"));
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userId, null, authorities);

                // 将用户名存入 details，供 OperationLogAspect 使用
                authentication.setDetails(username != null ? username : "unknown");

                SecurityContextHolder.getContext().setAuthentication(authentication);

                log.debug("UserContext 注入成功: userId={}, username={}, roles={}",
                        userId, username, roles);
            } catch (NumberFormatException e) {
                log.warn("无效的 X-User-Id Header: {}", userIdStr);
            }
        } else {
            log.debug("未找到 X-User-Id Header，可能是公开接口或 Gateway 未注入");
        }

        filterChain.doFilter(request, response);
    }
}
