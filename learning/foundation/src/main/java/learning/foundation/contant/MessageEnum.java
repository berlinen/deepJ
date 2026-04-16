package learning.foundation.contant;

/**
 * 错误码与默认提示信息枚举（基础阶段练习）。
 *
 * <p>约定：</p>
 * <ul>
 *   <li>{@code code} 用于机器识别与日志检索，需保持全局唯一。</li>
 *   <li>{@code message} 用于对外提示（可被 BizException 覆盖）。</li>
 * </ul>
 */
public enum MessageEnum {
  AUTH_UNAUTHORIZED("AUTH_401", "未登录或登录已失效"),
  AUTH_TOKEN_EXPIRED("AUTH_401_EXPIRED", "登录已过期，请重新登录"),
  FORBIDDEN("AUTH_403", "权限不足"),
  RESOURCE_NOT_FOUND("RES_404", "资源不存在"),
  DUPLICATE_RESOURCE("RES_409_DUP", "数据重复");

  private final String code;
  private final String message;

  MessageEnum(String code, String message) {
    this.code = code;
    this.message = message;
  }

  /**
   * @return 错误码（全局唯一）
   */
  public String getCode() {
    return code;
  }

  /**
   * @return 默认提示信息
   */
  public String getMessage() {
    return message;
  }
}
