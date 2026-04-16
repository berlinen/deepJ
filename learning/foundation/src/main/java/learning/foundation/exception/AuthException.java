package learning.foundation.exception;

import learning.foundation.contant.MessageEnum;

import java.util.Objects;

/**
 * 认证异常（未登录、Token 过期等）。
 *
 * <p>通常用于业务层“认证规则”校验失败。</p>
 */
public class AuthException extends BizException {

    /**
     * 创建未登录异常。
     */
    public AuthException() {
        super(MessageEnum.AUTH_UNAUTHORIZED);
    }

    /**
     * 创建未登录异常（自定义提示信息）。
     *
     * @param message 对外提示信息
     */
    public AuthException(String message) {
        super(MessageEnum.AUTH_UNAUTHORIZED, message);
    }

    /**
     * 创建未登录异常（自定义提示信息 + 异常链）。
     *
     * @param message 对外提示信息
     * @param cause 根因（可为 null）
     */
    public AuthException(String message, Throwable cause) {
        super(MessageEnum.AUTH_UNAUTHORIZED, message, cause);
    }

    /**
     * 创建未登录异常（保留异常链）。
     *
     * @param cause 根因（可为 null）
     */
    public AuthException(Throwable cause) {
        super(MessageEnum.AUTH_UNAUTHORIZED, null, cause);
    }

    /**
     * 创建认证异常（允许选择未登录或 token 过期）。
     *
     * @param error 只能是 {@link MessageEnum#AUTH_UNAUTHORIZED} 或 {@link MessageEnum#AUTH_TOKEN_EXPIRED}
     */
    public AuthException(MessageEnum error) {
        super(requireAuth(error));
    }

    /**
     * 创建认证异常（允许选择未登录或 token 过期，并可覆盖 message）。
     *
     * @param error 只能是 {@link MessageEnum#AUTH_UNAUTHORIZED} 或 {@link MessageEnum#AUTH_TOKEN_EXPIRED}
     * @param message 对外提示信息（可为 null）
     */
    public AuthException(MessageEnum error, String message) {
        super(requireAuth(error), message);
    }

    /**
     * 创建认证异常（允许选择未登录或 token 过期，并可覆盖 message + 保留异常链）。
     *
     * @param error 只能是 {@link MessageEnum#AUTH_UNAUTHORIZED} 或 {@link MessageEnum#AUTH_TOKEN_EXPIRED}
     * @param message 对外提示信息（可为 null）
     * @param cause 根因（可为 null）
     */
    public AuthException(MessageEnum error, String message, Throwable cause) {
        super(requireAuth(error), message, cause);
    }

    /**
     * 未登录快捷构造。
     *
     * @return AuthException
     */
    public static AuthException unauthorized() {
        return new AuthException(MessageEnum.AUTH_UNAUTHORIZED);
    }

    /**
     * token 过期快捷构造。
     *
     * @return AuthException
     */
    public static AuthException tokenExpired() {
        return new AuthException(MessageEnum.AUTH_TOKEN_EXPIRED);
    }

    private static MessageEnum requireAuth(MessageEnum error) {
        Objects.requireNonNull(error, "error must not be null");
        if (error == MessageEnum.AUTH_UNAUTHORIZED || error == MessageEnum.AUTH_TOKEN_EXPIRED) {
            return error;
        }
        throw new IllegalArgumentException("AuthException only supports auth errors: " + error);
    }
}

