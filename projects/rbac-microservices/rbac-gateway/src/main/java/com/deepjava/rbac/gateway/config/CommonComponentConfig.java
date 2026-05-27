package com.deepjava.rbac.gateway.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * 共享组件扫描配置 — 引入 rbac-common 中的 JwtUtils
 *
 * <h3>学习要点</h3>
 * <p><b>为什么需要手动 @ComponentScan？</b><br>
 * Gateway 启动类在 {@code com.deepjava.rbac.gateway} 包下，<br>
 * 默认只扫描该包及子包。JwtUtils 在 {@code com.deepjava.rbac.security} 包下，<br>
 * 不会被自动扫描到。需要手动指定 basePackages。</p>
 *
 * <p><b>为什么不扫描整个 com.deepjava.rbac？</b><br>
 * rbac-common 中的 GlobalExceptionHandler（@RestControllerAdvice）<br>
 * 是 Servlet 模式的异常处理，与 WebFlux 不兼容。<br>
 * 只扫描需要的包（security），避免引入不兼容的组件。</p>
 */
@Configuration
@ComponentScan(basePackages = "com.deepjava.rbac.security")
public class CommonComponentConfig {
}
