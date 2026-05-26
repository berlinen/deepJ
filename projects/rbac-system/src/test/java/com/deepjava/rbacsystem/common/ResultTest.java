package com.deepjava.rbacsystem.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Result / BusinessException / ErrorCode 单元测试
 *
 * <h3>学习要点</h3>
 * <p><b>1. 为什么这些是单元测试而不是集成测试？</b><br>
 * Result、BusinessException、ErrorCode 是纯 Java 类，不依赖 Spring 容器或数据库。<br>
 * 直接 new 对象测试即可，不需要 {@code @SpringBootTest}，所以是单元测试。<br>
 * 单元测试执行速度远快于集成测试（毫秒级 vs 秒级），应优先多写单元测试。</p>
 *
 * <p><b>2. 测试覆盖思路</b><br>
 * - Result.ok(data)：验证成功响应有 code=200、有 data、有 timestamp<br>
 * - Result.ok()：验证无数据时 data=null<br>
 * - Result.fail(code, msg)：验证失败响应有错误码和消息<br>
 * - Result.fail(ErrorCode)：验证从枚举构造的失败响应<br>
 * - BusinessException(ErrorCode)：验证异常携带错误码<br>
 * - BusinessException(code, msg)：验证自定义错误码+消息<br>
 * 每个测试覆盖一个工厂方法或构造方式，保证所有入口都有断言。</p>
 *
 * <p><b>3. 断言写法规范</b><br>
 * {@code assertEquals(expected, actual)}：注意参数顺序，expected 在前。<br>
 * {@code assertTrue/assertFalse}：条件表达式写在括号内。<br>
 * 企业实践：断言失败时的 message 参数很重要，写清楚"期望什么"帮助快速定位。</p>
 */
class ResultTest {

    @Test
    @DisplayName("Result.ok(data) 返回 200 + 数据")
    void ok_withData() {
        Result<String> result = Result.ok("hello");
        assertEquals(200, result.getCode());
        assertEquals("success", result.getMessage());
        assertEquals("hello", result.getData());
        assertTrue(result.getTimestamp() > 0);
    }

    @Test
    @DisplayName("Result.ok() 返回 200 + null 数据")
    void ok_noData() {
        Result<Void> result = Result.ok();
        assertEquals(200, result.getCode());
        assertNull(result.getData());
    }

    @Test
    @DisplayName("Result.fail(code, message) 返回错误码")
    void fail_withCode() {
        Result<Void> result = Result.fail(404, "not found");
        assertEquals(404, result.getCode());
        assertEquals("not found", result.getMessage());
        assertNull(result.getData());
    }

    @Test
    @DisplayName("Result.fail(ErrorCode) 从枚举构造")
    void fail_withErrorCode() {
        Result<Void> result = Result.fail(ErrorCode.UNAUTHORIZED);
        assertEquals(401, result.getCode());
        assertEquals("未认证，请先登录", result.getMessage());
    }

    @Test
    @DisplayName("BusinessException 携带错误码")
    void businessException() {
        BusinessException ex = new BusinessException(ErrorCode.USER_NOT_FOUND);
        assertEquals(1001, ex.getCode());
        assertEquals("用户不存在", ex.getMessage());
    }

    @Test
    @DisplayName("BusinessException 自定义 code + message")
    void businessException_custom() {
        BusinessException ex = new BusinessException(1099, "自定义业务错误");
        assertEquals(1099, ex.getCode());
        assertEquals("自定义业务错误", ex.getMessage());
    }
}
