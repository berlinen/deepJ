package learning.foundation.exception;

import learning.foundation.contant.MessageEnum;

import java.util.Objects;

/**
 * 业务异常基类（基础阶段练习）。
 *
 * <p>设计目标：</p>
 * <ul>
 *   <li>携带稳定的错误码（用于上层统一处理与日志检索）。</li>
 *   <li>默认使用 {@link MessageEnum} 的提示信息，也允许覆盖 message。</li>
 *   <li>支持异常链（cause），便于定位根因。</li>
 * </ul>
 */
public class BizException extends RuntimeException {
  private final MessageEnum error;
  private final String errorMessage;

  /**
   * 使用错误枚举构造异常，message 使用枚举默认值。
   *
   * @param error 错误枚举（非空）
   */
  public BizException(MessageEnum error) {
    this(error, null, null);
  }

  /**
   * 使用错误枚举与自定义 message 构造异常。
   *
   * @param error 错误枚举（非空）
   * @param message 覆盖的提示信息（可为 null，null 则使用枚举默认 message）
   */
  public BizException(MessageEnum error, String message) {
    this(error, message, null);
  }

  /**
   * 使用错误枚举、自定义 message 与 cause 构造异常。
   *
   * @param error 错误枚举（非空）
   * @param message 覆盖的提示信息（可为 null，null 则使用枚举默认 message）
   * @param cause 根因（可为 null）
   */
  public BizException(MessageEnum error, String message, Throwable cause) {
    super(resolveMessage(error, message), cause);
    this.error = Objects.requireNonNull(error, "error must not be null");
    this.errorMessage = resolveMessage(error, message);
  }

  /**
   * @return 错误枚举（非空）
   */
  public MessageEnum getError() {
    return error;
  }

  /**
   * @return 错误码（全局唯一）
   */
  public String getErrorCode() {
    return error.getCode();
  }

  /**
   * @return 对外提示信息
   */
  public String getErrorMessage() {
    return errorMessage;
  }

  private static String resolveMessage(MessageEnum error, String message) {
    Objects.requireNonNull(error, "error must not be null");
    return message != null ? message : error.getMessage();
  }
}
