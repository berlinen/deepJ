package com.deepjava.rbacsystem.security;

import com.deepjava.rbacsystem.common.ErrorCode;
import com.deepjava.rbacsystem.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 访问拒绝处理器 — 处理 Filter 层抛出的 403 异常
 *
 * <h3>学习要点</h3>
 * <p><b>AuthenticationEntryPoint vs AccessDeniedHandler</b><br>
 * - AuthenticationEntryPoint：处理"未认证"（401）→ 没登录就想访问受保护资源<br>
 * - AccessDeniedHandler：处理"已认证但无权限"（403）→ 登录了但角色不够<br>
 * 两者都是 Filter 层的异常处理，@RestControllerAdvice 管不到。</p>
 *
 * <p><b>什么时候触发？</b><br>
 * - @PreAuthorize("hasAuthority('user:delete')") 校验失败<br>
 * - SecurityFilterChain 中 anyRequest().hasRole('ADMIN') 不满足<br>
 * - 注意：Controller 层抛出的 AccessDeniedException 由 GlobalExceptionHandler 处理，
 *   Filter 层的才走这个 Handler</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        log.warn("权限不足: {} {}", request.getMethod(), request.getRequestURI());

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        Result<Void> result = Result.fail(ErrorCode.FORBIDDEN);
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}
