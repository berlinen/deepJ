package learning.foundation.exception;

import learning.foundation.contant.MessageEnum;

/**
 * 资源不存在异常。
 *
 * <p>通常用于业务层“查不到资源/不存在的资源 ID”场景。</p>
 */
public class ResourceNotFoundException extends BizException {

    /**
     * 创建资源不存在异常。
     */
    public ResourceNotFoundException() {
        super(MessageEnum.RESOURCE_NOT_FOUND);
    }

    /**
     * 创建资源不存在异常（自定义提示信息）。
     *
     * @param message 对外提示信息
     */
    public ResourceNotFoundException(String message) {
        super(MessageEnum.RESOURCE_NOT_FOUND, message);
    }

    /**
     * 创建资源不存在异常（自定义提示信息 + 异常链）。
     *
     * @param message 对外提示信息
     * @param cause 根因（可为 null）
     */
    public ResourceNotFoundException(String message, Throwable cause) {
        super(MessageEnum.RESOURCE_NOT_FOUND, message, cause);
    }

    /**
     * 创建资源不存在异常（保留异常链）。
     *
     * @param cause 根因（可为 null）
     */
    public ResourceNotFoundException(Throwable cause) {
        super(MessageEnum.RESOURCE_NOT_FOUND, null, cause);
    }
}

