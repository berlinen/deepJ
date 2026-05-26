package com.deepjava.rbacsystem.common;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 全局异常处理 — 拦截所有异常，统一转为 Result 响应
 *
 * <p>企业实践要点：
 * <ul>
 *   <li>业务异常（BusinessException）只 warn 日志，不打印堆栈</li>
 *   <li>参数校验异常返回 400 + 字段级错误详情</li>
 *   <li>未知异常返回 500，隐藏内部错误细节</li>
 *   <li>Security 异常需特殊处理，因为可能在 Filter 层抛出</li>
 * </ul>
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * 业务异常处理 — HTTP 200 + code != 200
     * <p>为什么业务异常返回 HTTP 200？<br>
     * 企业实践中，业务异常（如“用户不存在”）是可预期的，不是系统错误。
     * 前端统一通过 code 字段判断成功/失败，而不是依赖 HTTP 状态码。<br>
     * 日志级别为 WARN，不打印堆栈（避免日志垃圾）。</p>
     */
    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.OK)
    public Result<Void> handleBusinessException(BusinessException ex) {
        log.warn("业务异常: code={}, message={}", ex.getCode(), ex.getMessage());
        return Result.fail(ex.getCode(), ex.getMessage());
    }

    /**
     * 参数校验异常 — 当 @Valid 校验失败时触发
     * <p>收集所有字段级错误信息，返回 400。<br>
     * 例：username 为空 → {"username": "用户名不能为空"}</p>
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Map<String, String>> handleValidationException(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }
        return Result.fail(400, "参数校验失败");
    }

    /**
     * 权限不足 — 返回 403
     * <p>当 @PreAuthorize 或 SecurityFilterChain 拒绝访问时触发。<br>
     * 注意：如果异常在 Filter 层抛出（还未进入 Controller），
     * 则需要 AuthenticationEntryPoint 处理，而不是这里。</p>
     */
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Void> handleAccessDenied(AccessDeniedException ex) {
        return Result.fail(ErrorCode.FORBIDDEN);
    }

    /**
     * 认证失败 — 返回 401
     * <p>未登录或 Token 无效时触发。注意此处理仅对在 Controller 层抛出的异常生效。</p>
     */
    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Result<Void> handleAuthentication(AuthenticationException ex) {
        return Result.fail(ErrorCode.UNAUTHORIZED);
    }

    /**
     * 兜底异常处理 — 返回 500，隐藏内部错误细节
     * <p>安全规范：不要向客户端暴露内部错误堆栈（可能泄露数据库结构、密码等敏感信息）。<br>
     * 日志中记录完整异常 + 请求 URI，方便排查。</p>
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleException(Exception ex, HttpServletRequest request) {
        log.error("系统异常 [{}]: {}", request.getRequestURI(), ex.getMessage(), ex);
        return Result.fail(ErrorCode.INTERNAL_ERROR);
    }
}
