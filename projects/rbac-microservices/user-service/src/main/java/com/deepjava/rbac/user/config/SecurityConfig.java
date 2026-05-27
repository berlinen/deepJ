package com.deepjava.rbac.user.config;

import com.deepjava.rbac.user.security.DynamicAuthorizationManager;
import com.deepjava.rbac.user.security.UserContextFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 配置 — 微服务版本（信任 Gateway Header）
 *
 * <h3>与单体版 SecurityConfig 的关键区别</h3>
 *
 * <p><b>单体版</b>：<br>
 * - 自己解析 JWT（JwtAuthenticationFilter）<br>
 * - 自己处理 401/403（JwtAuthenticationEntryPoint + JwtAccessDeniedHandler）<br>
 * - 需要 JwtUtils 依赖</p>
 *
 * <p><b>微服务版</b>：<br>
 * - JWT 校验由 Gateway 集中处理<br>
 * - 用 UserContextFilter 读取 Gateway 传递的 X-User-Id Header<br>
 * - 不需要 JwtUtils、JwtAuthenticationFilter、EntryPoint、DeniedHandler<br>
 * - 安全边界从"每个服务自己校验"变为"Gateway 统一校验 + 下游信任"</p>
 *
 * <p><b>学习要点：微服务安全边界模型</b><br>
 * 这种模式叫 <b>"API Gateway 认证卸载"</b>：<br>
 * - Gateway 是唯一对外暴露的入口，负责认证（JWT 校验）<br>
 * - 下游服务不对外暴露，只接受 Gateway 转发的请求<br>
 * - 下游服务信任 Gateway 传递的 Header，不再重复校验<br>
 * 优势：减少重复计算、简化下游服务、集中管理认证策略。</p>
 *
 * <p><b>面试追问：如果 Gateway 挂了怎么办？</b><br>
 * - 单点故障：Gateway 需要高可用部署（多实例 + 负载均衡）<br>
 * - 降级策略：关键服务可以保留自己的认证能力（降级为单体模式）<br>
 * - 监控告警：Gateway 健康检查 + 自动扩容</p>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserContextFilter userContextFilter;
    private final DynamicAuthorizationManager dynamicAuthorizationManager;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // H2 控制台（仅 dev 环境）
                .requestMatchers("/h2-console/**").permitAll()
                // 健康检查端点（Nacos/Gateway 探活用）
                .requestMatchers("/actuator/**").permitAll()
                // 其余走动态 RBAC 鉴权
                .anyRequest().access(dynamicAuthorizationManager)
            )
            // UserContextFilter 在 UsernamePasswordAuthenticationFilter 之前执行
            // 从 Gateway Header 中提取 X-User-Id → 注入 SecurityContext
            .addFilterBefore(userContextFilter, UsernamePasswordAuthenticationFilter.class)
            .headers(headers -> headers.frameOptions(fo -> fo.sameOrigin()));

        return http.build();
    }
}
