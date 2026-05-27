package com.deepjava.rbac.user.security;

import com.deepjava.rbac.user.service.PermissionCacheService;
import com.deepjava.rbac.user.service.UserPermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 动态权限校验管理器 — 微服务版本
 *
 * <h3>与单体版本的区别</h3>
 * <p>核心逻辑相同，唯一区别是 userId 的来源：<br>
 * - 单体版：从 JwtAuthenticationFilter 解析 JWT Token 获取 userId<br>
 * - 微服务版：从 UserContextFilter 读取 Gateway 传递的 X-User-Id Header 获取 userId<br>
 * 两者最终都将 userId 存入 SecurityContext 的 Authentication.principal 中。</p>
 *
 * <h3>学习要点</h3>
 * <p><b>鉴权流程（4 步）</b>：<br>
 * 1) 从请求中提取 HTTP 方法 + URI<br>
 * 2) 查询该 URL 需要哪些权限（PermissionCacheService → Redis 缓存）<br>
 * 3) URL 不在权限表中 → 需要认证但不需要特定权限<br>
 * 4) URL 在权限表中 → 查询用户权限（UserPermissionService → Redis 缓存），判断是否有交集</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DynamicAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    private final PermissionCacheService permissionCacheService;
    private final UserPermissionService userPermissionService;

    @Override
    public AuthorizationDecision check(Supplier<Authentication> authentication,
                                       RequestAuthorizationContext context) {
        HttpServletRequest request = context.getRequest();
        String method = request.getMethod();
        String uri = request.getRequestURI();

        // 1. 查询该 URL 需要哪些权限（支持通配符匹配）
        List<String> requiredPerms = findRequiredPermissions(method, uri);

        // 2. 获取当前认证用户
        Authentication auth = authentication.get();
        boolean isAuthenticated = auth != null && auth.isAuthenticated()
                && !(auth.getPrincipal() instanceof String);

        // 3. URL 不在权限表中 → 需要认证但不需要特定权限
        if (requiredPerms.isEmpty()) {
            log.debug("非权限表接口，仅需认证: {} {} authenticated={}", method, uri, isAuthenticated);
            return new AuthorizationDecision(isAuthenticated);
        }

        // 4. URL 在权限表中，必须认证
        if (!isAuthenticated) {
            log.warn("未认证用户访问受保护接口: {} {}", method, uri);
            return new AuthorizationDecision(false);
        }

        // 5. 从 Authentication 中提取 userId（UserContextFilter 设置的 principal）
        Object principal = auth.getPrincipal();
        if (!(principal instanceof Long userId)) {
            log.warn("认证对象 principal 不是 Long 类型: {}", principal.getClass().getName());
            return new AuthorizationDecision(false);
        }

        // 6. 查询用户权限集合（Redis 缓存优先）
        Set<String> userPerms = userPermissionService.getUserPermissionCodes(userId);

        // 7. 判断：用户权限 ∩ 所需权限 ≠ 空 → 有权限
        boolean granted = requiredPerms.stream().anyMatch(userPerms::contains);

        if (granted) {
            log.debug("权限校验通过: {} {} userId={}", method, uri, userId);
        } else {
            log.warn("权限不足: {} {} userId={} required={} has={}",
                    method, uri, userId, requiredPerms, userPerms);
        }

        return new AuthorizationDecision(granted);
    }

    private List<String> findRequiredPermissions(String method, String uri) {
        // 精确匹配
        List<String> exact = permissionCacheService.getRequiredPermissions(method, uri);
        if (!exact.isEmpty()) return exact;

        // 通配符匹配
        List<String> matched = new java.util.ArrayList<>();
        Map<String, List<String>> allPerms = permissionCacheService.getUrlPermissionMap();
        for (Map.Entry<String, List<String>> entry : allPerms.entrySet()) {
            if (matchPattern(entry.getKey(), method, uri)) {
                matched.addAll(entry.getValue());
            }
        }
        return matched;
    }

    private boolean matchPattern(String pattern, String method, String uri) {
        int colonIdx = pattern.indexOf(':');
        if (colonIdx < 0) return false;

        String patternMethod = pattern.substring(0, colonIdx);
        String patternUri = pattern.substring(colonIdx + 1);

        if (!"ALL".equals(patternMethod) && !patternMethod.equalsIgnoreCase(method)) return false;
        if (patternUri.equals(uri)) return true;

        if (patternUri.endsWith("/**")) {
            String prefix = patternUri.substring(0, patternUri.length() - 3);
            return uri.startsWith(prefix);
        }
        if (patternUri.endsWith("/*")) {
            String prefix = patternUri.substring(0, patternUri.length() - 2);
            if (!uri.startsWith(prefix)) return false;
            String suffix = uri.substring(prefix.length());
            return !suffix.isEmpty() && !suffix.substring(1).contains("/");
        }
        return false;
    }
}
