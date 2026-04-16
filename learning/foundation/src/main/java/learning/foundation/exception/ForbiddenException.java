package learning.foundation.exception;

import learning.foundation.contant.MessageEnum;

/**
 * 权限不足异常。
 *
 * <p>通常用于业务层“授权规则”校验失败。</p>
 */
public class ForbiddenException extends BizException {

    /**
     * 创建权限不足异常。
     */
    public ForbiddenException() {
        super(MessageEnum.FORBIDDEN);
    }

    /**
     * 创建权限不足异常（自定义提示信息）。
     *
     * @param message 对外提示信息
     */
    public ForbiddenException(String message) {
        super(MessageEnum.FORBIDDEN, message);
    }

    /**
     * 创建权限不足异常（自定义提示信息 + 异常链）。
     *
     * @param message 对外提示信息
     * @param cause 根因（可为 null）
     */
    public ForbiddenException(String message, Throwable cause) {
        super(MessageEnum.FORBIDDEN, message, cause);
    }

    /**
     * 创建权限不足异常（保留异常链）。
     *
     * @param cause 根因（可为 null）
     */
    public ForbiddenException(Throwable cause) {
        super(MessageEnum.FORBIDDEN, null, cause);
    }
}

