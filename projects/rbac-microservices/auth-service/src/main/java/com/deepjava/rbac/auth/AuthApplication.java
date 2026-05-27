package com.deepjava.rbac.auth;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * 认证服务启动类
 *
 * <h3>学习要点</h3>
 * <p><b>微服务中的认证服务职责</b>：<br>
 * - 登录（验证用户名密码 → 生成双 Token）<br>
 * - 刷新 Token（验证 Refresh Token → 生成新双 Token）<br>
 * - 退出（删除 Redis 中的 Refresh Token）<br>
 * JWT 校验由 Gateway 的 GlobalFilter 统一处理，auth-service 只负责签发和刷新。</p>
 *
 * <p><b>包扫描说明</b>：<br>
 * - {@code com.deepjava.rbac.auth}：本服务代码<br>
 * - {@code com.deepjava.rbac.common}：共享异常处理、ErrorCode<br>
 * - {@code com.deepjava.rbac.security}：JwtUtils（Token 生成/解析）</p>
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.deepjava.rbac.auth", "com.deepjava.rbac.common", "com.deepjava.rbac.security"})
@MapperScan("com.deepjava.rbac.auth.mapper")
public class AuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}
