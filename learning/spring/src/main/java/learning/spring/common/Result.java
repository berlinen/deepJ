package learning.spring.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一响应体 — 所有 API 返回此格式
 *
 * <h3>学习要点</h3>
 * <p><b>为什么需要统一响应体？</b><br>
 * 前后端约定：前端统一通过 code 判断请求成功/失败，而不是解析不同的 HTTP 状态码。<br>
 * 所有接口返回统一格式，前端只需写一套解析逻辑。</p>
 *
 * <p><b>泛型设计</b><br>
 * {@code Result<T>} 中 T 是 data 的类型。成功时 T 是业务对象，失败时 T 为 null。<br>
 * 静态工厂方法 ok()/fail() 返回统一类型，避免手动 new。</p>
 *
 * <p><b>JSON 示例</b><br>
 * 成功：{@code {"code":200, "message":"success", "data":{...}, "timestamp":1716618000000}}<br>
 * 失败：{@code {"code":1001, "message":"用户不存在", "data":null, "timestamp":1716618000000}}</p>
 *
 * @author deepJava 学习练习
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {

    /** 业务状态码：200=成功，其他=失败 */
    private int code;

    /** 人可读的描述信息 */
    private String message;

    /** 业务数据（成功时有值，失败时为 null） */
    private T data;

    /** 时间戳（毫秒级） */
    private long timestamp;

    // ============ 静态工厂方法 ============

    /**
     * 成功，带数据
     * <p>用法：{@code Result.ok(userList)}</p>
     */
    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "success", data, System.currentTimeMillis());
    }

    /**
     * 成功，无数据（如删除操作）
     * <p>用法：{@code Result.ok()}</p>
     */
    public static <T> Result<T> ok() {
        return ok(null);
    }

    /**
     * 失败，自定义错误码和消息
     * <p>用法：{@code Result.fail(1001, "用户不存在")}</p>
     */
    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null, System.currentTimeMillis());
    }

    /**
     * 失败，用 ErrorCode 枚举（推荐方式，类型安全）
     * <p>用法：{@code Result.fail(ErrorCode.USER_NOT_FOUND)}</p>
     */
    public static <T> Result<T> fail(ErrorCode errorCode) {
        return fail(errorCode.getCode(), errorCode.getMessage());
    }
}
