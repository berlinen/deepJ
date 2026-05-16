package learning.spring.mvc.common;

/**
 * 企业接口统一响应体。
 *
 * @param code 业务状态码
 * @param data 响应数据
 * @param message 响应说明
 * @param <T> 数据类型
 */
public record ApiResult<T>(int code, T data, String message) {

    public static <T> ApiResult<T> success(T data) {
        return new ApiResult<>(200, data, "success");
    }

    public static <T> ApiResult<T> failure(int code, String message) {
        return new ApiResult<>(code, null, message);
    }
}
