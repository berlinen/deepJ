package com.deepjava.rbacsystem.security;

import com.deepjava.rbacsystem.common.ErrorCode;
import com.deepjava.rbacsystem.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 认证入口点 — 处理 Filter 层抛出的 401 异常
 *
 * <h3>学习要点</h3>
 * <p><b>为什么需要这个类？@RestControllerAdvice 不够吗？</b><br>
 * 关键区别：<br>
 * - @RestControllerAdvice 只能拦截 Controller 层抛出的异常<br>
 * - Spring Security 的 Filter 在 Controller 之前执行，如果 Filter 层抛异常，
 *   @ExceptionHandler 是捕获不到的<br>
 * - 所以必须实现 AuthenticationEntryPoint（401）和 AccessDeniedHandler（403）<br>
 * 分别处理 Filter 层的认证和授权异常。</p>
 *
 * <p><b>为什么返回 JSON 而不是重定向到登录页？</b><br>
 * 前后端分离的 REST API 不使用登录页面，前端根据 HTTP 状态码和 code 字段决定行为：<br>
 * - 401 → 跳转登录页<br>
 * - 403 → 显示"无权限"提示</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        log.warn("未认证访问: {} {}", request.getMethod(), request.getRequestURI());

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        Result<Void> result = Result.fail(ErrorCode.UNAUTHORIZED);
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}
