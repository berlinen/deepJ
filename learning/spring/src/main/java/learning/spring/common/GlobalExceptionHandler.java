package learning.spring.common;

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
 * <h3>学习要点</h3>
 * <p><b>两个核心注解</b><br>
 * - {@code @RestControllerAdvice}：监听所有 Controller 的异常 + 自动返回 JSON<br>
 * - {@code @ExceptionHandler(XxxException.class)}：当抛出指定类型异常时，走这个方法</p>
 *
 * <p><b>企业实践要点</b><br>
 * <ul>
 *   <li>业务异常（BusinessException）只 warn 日志，不打印堆栈</li>
 *   <li>参数校验异常返回 400 + 字段级错误详情</li>
 *   <li>未知异常返回 500，隐藏内部错误细节（安全规范）</li>
 * </ul></p>
 *
 * <p><b>basePackages 限定</b><br>
 * 只拦截 learning.spring.common 包下的 Controller 异常，
 * 避免与 mvc.common 包的 GlobalExceptionHandler 冲突。</p>
 *
 * @author deepJava 学习练习
 */
@RestControllerAdvice(basePackages = "learning.spring.common")
@Slf4j
public class GlobalExceptionHandler {

    /**
     * ① 业务异常处理 — HTTP 200 + code != 200
     *
     * <p><b>为什么业务异常返回 HTTP 200？</b><br>
     * 因为"用户不存在"不是系统错误，是可预期的正常业务流。<br>
     * 前端收到 HTTP 200 后看 code 字段判断成功/失败。<br>
     * 日志级别为 WARN，不打印堆栈（避免日志垃圾）。</p>
     */
    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.OK)
    public Result<Void> handleBusinessException(BusinessException ex) {
        log.warn("业务异常: code={}, message={}", ex.getCode(), ex.getMessage());
        return Result.fail(ex.getCode(), ex.getMessage());
    }

    /**
     * ② 参数校验异常 — HTTP 400
     *
     * <p>当 Controller 方法参数标注了 {@code @Valid}，校验失败时触发。<br>
     * 收集所有字段级错误信息返回给前端。</p>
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
     * ③ 权限不足 — HTTP 403
     *
     * <p>当 @PreAuthorize 或 SecurityFilterChain 拒绝访问时触发。</p>
     */
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Void> handleAccessDenied(AccessDeniedException ex) {
        return Result.fail(ErrorCode.FORBIDDEN);
    }

    /**
     * ④ 认证失败 — HTTP 401
     */
    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Result<Void> handleAuthentication(AuthenticationException ex) {
        return Result.fail(ErrorCode.UNAUTHORIZED);
    }

    /**
     * ⑤ 兜底异常处理 — HTTP 500，隐藏内部错误细节
     *
     * <p><b>安全规范</b>：不要向客户端暴露内部错误堆栈<br>
     * （可能泄露数据库结构、密码等敏感信息）。<br>
     * 日志中记录完整异常 + 请求 URI，方便排查。</p>
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleException(Exception ex, HttpServletRequest request) {
        log.error("系统异常 [{}]: {}", request.getRequestURI(), ex.getMessage(), ex);
        return Result.fail(ErrorCode.INTERNAL_ERROR);
    }
}
