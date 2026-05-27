package com.deepjava.rbac.auth.controller;

import com.deepjava.rbac.auth.service.AuthService;
import com.deepjava.rbac.common.Result;
import com.deepjava.rbac.dto.LoginRequest;
import com.deepjava.rbac.dto.LoginResponse;
import com.deepjava.rbac.dto.RefreshRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证控制器 — 登录、刷新 Token、退出
 *
 * <p>微服务改造要点：<br>
 * - 登录/刷新是公开接口，Gateway 白名单放行，不需要 Token<br>
 * - 退出需要从 Gateway 透传的 X-User-Id Header 获取 userId<br>
 * - 不需要 SecurityContext（Gateway 已处理 JWT，下游信任 Header）</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** 登录 — 验证用户名密码，返回双 Token */
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    /** 刷新 Token — 用 Refresh Token 换新的 Access Token */
    @PostMapping("/refresh")
    public Result<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return Result.ok(authService.refresh(request));
    }

    /**
     * 退出登录 — 删除 Refresh Token
     *
     * <p>从 Gateway 透传的 X-User-Id Header 获取当前用户 ID。<br>
     * 这是微服务架构中的标准模式：下游服务信任 Gateway 注入的 Header。</p>
     */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "X-User-Id", required = false) String userId) {
        if (userId != null) {
            authService.logout(Long.valueOf(userId));
        }
        return Result.ok();
    }
}
