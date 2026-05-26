package com.deepjava.rbacsystem.security;

import com.deepjava.rbacsystem.service.PermissionCacheService;
import com.deepjava.rbacsystem.service.UserPermissionService;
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
 * 动态权限校验管理器 — 根据请求 URL + 方法从数据库动态鉴权
 *
 * <h3>学习要点</h3>
 * <p><b>1. Spring Security 6 的授权模型</b><br>
 * Spring Security 6 用 {@code AuthorizationManager<RequestAuthorizationContext>} 替代了
 * 旧版的 {@code FilterSecurityInterceptor + AccessDecisionManager + AccessDecisionVoter} 三件套。<br>
 * 新模型更简洁：实现 {@code check()} 方法，返回 {@code AuthorizationDecision(true/false)} 即可。<br>
 * 面试追问：FilterSecurityInterceptor 还能用吗？→ 可以，但已标记为 deprecated，新项目用 AuthorizationManager。</p>
 *
 * <p><b>2. 动态鉴权 vs 静态鉴权</b><br>
 * - 静态鉴权：在 SecurityConfig 中硬编码 {@code .requestMatchers("/api/v1/users").hasAuthority("user:list")}<br>
 *   缺点：每次新增接口都要改代码 + 重启服务<br>
 * - 动态鉴权：从数据库读取 URL→权限映射，运行时动态判断<br>
 *   优点：修改数据库即可生效，无需重启；管理员可在后台配置权限</p>
 *
 * <p><b>3. 鉴权流程（4 步）</b><br>
 * 1) 从请求中提取 HTTP 方法 + URI<br>
 * 2) 查询该 URL 需要哪些权限（PermissionCacheService）<br>
 * 3) URL 不在权限表中 → 需要认证但不需要特定权限<br>
 * 4) URL 在权限表中 → 查询用户权限，判断是否有交集</p>
 *
 * <p><b>4. "非权限表接口"的判断逻辑</b><br>
 * 如果一个 URL 在 sys_permission 表中没有记录，说明它不需要特定权限，但仍然需要认证。<br>
 * 这等价于旧版的 {@code .anyRequest().authenticated()}。<br>
 * 而 {@code /api/v1/auth/**} 和 {@code /h2-console/**} 在 SecurityConfig 中已配置 permitAll，
 * 不会进入 DynamicAuthorizationManager。</p>
 *
 * <p><b>5. 面试追问：权限变更后如何立即生效？</b><br>
 * - 修改数据库权限配置<br>
 * - 调用 PermissionCacheService.refreshCache() 刷新 URL→权限映射缓存<br>
 * - 调用 UserPermissionService.clearUserPermCache(userId) 清除用户权限缓存<br>
 * - 下次请求时缓存 miss，从 DB 重新加载，权限立即生效<br>
 * 企业实践：管理后台修改权限后，发送 MQ 消息，所有节点消费消息后刷新缓存。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DynamicAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    private final PermissionCacheService permissionCacheService;
    private final UserPermissionService userPermissionService;

    /**
     * 动态权限校验入口
     *
     * <p>Spring Security 在请求通过 JwtFilter 认证后，调用此方法判断是否有权限。<br>
     * 返回 {@code new AuthorizationDecision(true)} = 放行，{@code false} = 拒绝（触发 403）。</p>
     *
     * @param authentication 认证信息供应器（延迟加载，只在需要时获取）
     * @param context        请求上下文，包含 HttpServletRequest
     * @return 授权决策
     */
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

        // 3. URL 不在权限表中 → 需要认证但不需要特定权限（即 .authenticated() 语义）
        if (requiredPerms.isEmpty()) {
            log.debug("非权限表接口，仅需认证: {} {} authenticated={}", method, uri, isAuthenticated);
            return new AuthorizationDecision(isAuthenticated);
        }

        // 4. URL 在权限表中，必须认证
        if (!isAuthenticated) {
            log.warn("未认证用户访问受保护接口: {} {}", method, uri);
            return new AuthorizationDecision(false);
        }

        // 4. 从 Authentication 中提取 userId（JwtAuthenticationFilter 设置的 principal）
        Object principal = auth.getPrincipal();
        if (!(principal instanceof Long userId)) {
            log.warn("认证对象 principal 不是 Long 类型: {}", principal.getClass().getName());
            return new AuthorizationDecision(false);
        }

        // 5. 查询用户权限集合
        Set<String> userPerms = userPermissionService.getUserPermissionCodes(userId);

        // 6. 判断：用户权限 ∩ 所需权限 ≠ 空 → 有权限
        boolean granted = requiredPerms.stream().anyMatch(userPerms::contains);

        if (granted) {
            log.debug("权限校验通过: {} {} userId={}", method, uri, userId);
        } else {
            log.warn("权限不足: {} {} userId={} required={} has={}",
                    method, uri, userId, requiredPerms, userPerms);
        }

        return new AuthorizationDecision(granted);
    }

    /**
     * 查找请求 URL 需要的权限（支持通配符匹配）
     *
     * <p>匹配优先级：<br>
     * 1. 精确匹配：{@code "GET:/api/v1/users"} 直接命中<br>
     * 2. 通配符匹配：{@code "DELETE:/api/v1/users/*"} 匹配 {@code "/api/v1/users/1"}<br>
     * 3. 双星号匹配：{@code "ALL:/api/v1/roles/**"} 匹配所有子路径</p>
     *
     * <p>面试追问：为什么不用 AntPathMatcher？→ AntPathMatcher 功能更强但性能较差，
     * 简单的 * 和 ** 通配符手写更高效。生产环境如果路由规则复杂可以用 AntPathMatcher。</p>
     *
     * @param method HTTP 方法
     * @param uri    请求 URI
     * @return 所需权限列表
     */
    private List<String> findRequiredPermissions(String method, String uri) {
        // 1. 先尝试精确匹配
        List<String> exact = permissionCacheService.getRequiredPermissions(method, uri);
        if (!exact.isEmpty()) {
            return exact;
        }

        // 2. 通配符匹配：遍历缓存中的所有 Key
        List<String> matched = new java.util.ArrayList<>();
        Map<String, List<String>> allPerms = permissionCacheService.getUrlPermissionMap();

        for (Map.Entry<String, List<String>> entry : allPerms.entrySet()) {
            String pattern = entry.getKey();
            if (matchPattern(pattern, method, uri)) {
                matched.addAll(entry.getValue());
            }
        }

        return matched;
    }

    /**
     * 检查模式是否匹配请求的 method + uri
     *
     * <p>模式格式：{@code "METHOD:URL"}，如 {@code "DELETE:/api/v1/users/*"}<br>
     * 通配符规则：<br>
     * - {@code *} 匹配一层路径（不含 /）<br>
     * - {@code **} 匹配多层路径（含 /）<br>
     * - 方法部分必须精确匹配或为 "ALL"</p>
     *
     * @param pattern 缓存 Key（如 "DELETE:/api/v1/users/*"）
     * @param method  请求 HTTP 方法
     * @param uri     请求 URI
     * @return 是否匹配
     */
    private boolean matchPattern(String pattern, String method, String uri) {
        int colonIdx = pattern.indexOf(':');
        if (colonIdx < 0) return false;

        String patternMethod = pattern.substring(0, colonIdx);
        String patternUri = pattern.substring(colonIdx + 1);

        // 方法匹配：精确匹配或 "ALL"
        if (!"ALL".equals(patternMethod) && !patternMethod.equalsIgnoreCase(method)) {
            return false;
        }

        // URI 匹配
        if (patternUri.equals(uri)) return true;

        // 简单通配符匹配
        if (patternUri.endsWith("/**")) {
            // ** 匹配所有子路径
            String prefix = patternUri.substring(0, patternUri.length() - 3);
            return uri.startsWith(prefix);
        }
        if (patternUri.endsWith("/*")) {
            // * 匹配一层路径
            String prefix = patternUri.substring(0, patternUri.length() - 2);
            if (!uri.startsWith(prefix)) return false;
            String suffix = uri.substring(prefix.length());
            // * 只匹配一层，即 suffix 不能包含 /
            return !suffix.isEmpty() && !suffix.substring(1).contains("/");
        }

        return false;
    }
}
