package learning.foundation.exception;

import learning.foundation.contant.MessageEnum;

/**
 * 数据重复异常。
 *
 * <p>通常用于业务层“唯一约束冲突/重复创建”场景。</p>
 */
public class DuplicateException extends BizException {

    /**
     * 创建数据重复异常。
     */
    public DuplicateException() {
        super(MessageEnum.DUPLICATE_RESOURCE);
    }

    /**
     * 创建数据重复异常（自定义提示信息）。
     *
     * @param message 对外提示信息
     */
    public DuplicateException(String message) {
        super(MessageEnum.DUPLICATE_RESOURCE, message);
    }

    /**
     * 创建数据重复异常（自定义提示信息 + 异常链）。
     *
     * @param message 对外提示信息
     * @param cause 根因（可为 null）
     */
    public DuplicateException(String message, Throwable cause) {
        super(MessageEnum.DUPLICATE_RESOURCE, message, cause);
    }

    /**
     * 创建数据重复异常（保留异常链）。
     *
     * @param cause 根因（可为 null）
     */
    public DuplicateException(Throwable cause) {
        super(MessageEnum.DUPLICATE_RESOURCE, null, cause);
    }
}

