package com.deepjava.rbacsystem.controller;

import com.deepjava.rbacsystem.common.Result;
import com.deepjava.rbacsystem.dto.LoginRequest;
import com.deepjava.rbacsystem.dto.LoginResponse;
import com.deepjava.rbacsystem.dto.RefreshRequest;
import com.deepjava.rbacsystem.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证控制器 — 登录、刷新 Token、退出
 *
 * <h3>学习要点</h3>
 * <p><b>1. RESTful API 设计</b><br>
 * - POST /api/v1/auth/login → 登录（创建 Token，用 POST）<br>
 * - POST /api/v1/auth/refresh → 刷新 Token<br>
 * - POST /api/v1/auth/logout → 退出（不是 DELETE，因为"销毁 Token"是动作）<br>
 * 所有路径在 SecurityConfig 中 permitAll()，不需要 Token。</p>
 *
 * <p><b>2. @Valid 参数校验</b><br>
 * {@code @Valid @RequestBody LoginRequest} 触发 JSR 380 校验：<br>
 * - @NotBlank → 字段不能为空<br>
 * - 校验失败抛 MethodArgumentNotValidException → GlobalExceptionHandler 捕获</p>
 *
 * <p><b>3. 从 SecurityContext 获取当前用户</b><br>
 * {@code SecurityContextHolder.getContext().getAuthentication().getPrincipal()}<br>
 * 在 JwtAuthenticationFilter 中我们设 principal = userId（Long 类型），<br>
 * 所以这里强转 Long 即可。</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 登录 — 验证用户名密码，返回双 Token
     */
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    /**
     * 刷新 Token — 用 Refresh Token 换新的 Access Token
     */
    @PostMapping("/refresh")
    public Result<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return Result.ok(authService.refresh(request));
    }

    /**
     * 退出登录 — 删除 Refresh Token
     * <p>Access Token 在过期前仍有效（JWT 无状态），但无法刷新。</p>
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Long userId) {
            authService.logout(userId);
        }
        return Result.ok();
    }
}
