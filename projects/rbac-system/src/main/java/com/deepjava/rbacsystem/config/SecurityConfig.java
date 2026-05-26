package com.deepjava.rbacsystem.config;

import com.deepjava.rbacsystem.security.JwtAccessDeniedHandler;
import com.deepjava.rbacsystem.security.JwtAuthenticationEntryPoint;
import com.deepjava.rbacsystem.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 配置 — 模块三：JWT 认证完整配置
 *
 * <h3>学习要点</h3>
 * <p><b>1. SecurityFilterChain Bean</b><br>
 * Spring Security 6 不再继承 WebSecurityConfigurerAdapter，而是用 Bean 方式配置。
 * 所有安全规则通过 HttpSecurity 链式调用构建，最终 build() 出一个 SecurityFilterChain。</p>
 *
 * <p><b>2. JwtAuthenticationFilter 注册位置</b><br>
 * {@code addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)}<br>
 * JWT Filter 必须在 UsernamePasswordAuthenticationFilter 之前执行，<br>
 * 因为 Spring Security 默认的表单登录 Filter 不适用于 JWT 场景。</p>
 *
 * <p><b>3. CSRF 关闭</b><br>
 * CSRF（跨站请求伪造）防护基于 Session 和 Cookie 实现。
 * 本项目采用 JWT 无状态认证（Token 在 Header 中，不在 Cookie 中），
 * 因此不需要 CSRF 保护。如果不禁用，POST/PUT/DELETE 请求会返回 403。</p>
 *
 * <p><b>4. SessionCreationPolicy.STATELESS</b><br>
 * 明确告诉 Spring Security 不要创建或使用 HTTP Session。
 * 每个请求必须携带 JWT Token，服务端不依赖 Session 保持登录状态。</p>
 *
 * <p><b>5. exceptionHandling</b><br>
 * - authenticationEntryPoint：Filter 层的 401 异常处理（未认证）<br>
 * - accessDeniedHandler：Filter 层的 403 异常处理（无权限）<br>
 * 为什么不用 @RestControllerAdvice？→ Filter 层的异常早于 Controller，@ExceptionHandler 管不到。</p>
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;

    /**
     * BCrypt 密码编码器
     * <p>密码存储规范：永远不要明文存储密码。BCrypt 自动加盐，
     * 每次编码同一密码产生不同哈希，有效抵抗彩虹表攻击。<br>
     * 验证时：passwordEncoder.matches(明文, 哈希) → boolean</p>
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 安全过滤链 — 定义请求认证和授权规则
     * <p>执行顺序：请求到达 → CSRF 检查 → JwtFilter → 认证/授权 → Controller</p>
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // CSRF：基于 Session/Cookie 的防护机制，JWT 在 Header 中传递，不受 CSRF 攻击影响，故禁用
            .csrf(csrf -> csrf.disable())
            // Session：STATELESS = 不创建、不读取 Session，每个请求必须自带认证信息（JWT）
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // 授权规则：按顺序匹配，第一个命中的规则生效
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/h2-console/**").permitAll()  // H2 数据库控制台（仅 dev 环境）
                .requestMatchers("/api/v1/auth/**").permitAll() // 登录/注册/刷新 Token 接口
                .anyRequest().authenticated()                    // 其他接口必须携带有效 JWT
            )
            // 异常处理：Filter 层的 401/403 返回 JSON（@RestControllerAdvice 管不到 Filter 层）
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                .accessDeniedHandler(jwtAccessDeniedHandler)
            )
            // JWT 过滤器：在 UsernamePasswordAuthenticationFilter 之前执行
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            // 响应头：sameOrigin 允许同源 iframe（H2 console 需要），生产环境应改为 DENY
            .headers(headers -> headers.frameOptions(fo -> fo.sameOrigin()));

        return http.build();
    }
}
