package learning.spring.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 统一基础设施单元测试 — 不需要 Spring 容器
 *
 * <h3>学习要点</h3>
 * <p><b>纯 Java 类的单元测试</b><br>
 * Result、ErrorCode、BusinessException、PageResult 都是普通 Java 类，
 * 不需要 @SpringBootTest，直接 new 对象测试即可。速度快、隔离好。</p>
 *
 * <p><b>@Nested 分组</b><br>
 * 把相关测试按类分组，测试报告更清晰：
 * <pre>
 * CommonTest
 * ├── ResultTest
 * │   ├── ok_shouldReturn200WithData
 * │   └── ...
 * ├── ErrorCodeTest
 * │   └── ...
 * └── ...
 * </pre></p>
 *
 * @author deepJava 学习练习
 */
@DisplayName("统一基础设施单元测试")
class CommonTest {

    // ============ Result 测试 ============

    @Nested
    @DisplayName("Result 统一响应体")
    class ResultTest {

        @Test
        @DisplayName("ok(data) — 成功时 code=200，data 有值")
        void ok_shouldReturn200WithData() {
            Result<String> result = Result.ok("hello");

            assertEquals(200, result.getCode());
            assertEquals("success", result.getMessage());
            assertEquals("hello", result.getData());
            assertTrue(result.getTimestamp() > 0);
        }

        @Test
        @DisplayName("ok() — 成功无数据时 data=null")
        void ok_noData_shouldReturnNullData() {
            Result<Void> result = Result.ok();

            assertEquals(200, result.getCode());
            assertNull(result.getData());
        }

        @Test
        @DisplayName("fail(code, msg) — 失败时 data=null")
        void fail_shouldReturnErrorCodeAndMessage() {
            Result<Void> result = Result.fail(1001, "用户不存在");

            assertEquals(1001, result.getCode());
            assertEquals("用户不存在", result.getMessage());
            assertNull(result.getData());
        }

        @Test
        @DisplayName("fail(ErrorCode) — 用枚举创建失败响应")
        void fail_withErrorCode_shouldUseEnumValues() {
            Result<Void> result = Result.fail(ErrorCode.USER_NOT_FOUND);

            assertEquals(1001, result.getCode());
            assertEquals("用户不存在", result.getMessage());
        }

        @Test
        @DisplayName("ok(list) — 泛型支持 List 类型")
        void ok_withList_shouldWork() {
            List<String> data = List.of("a", "b", "c");
            Result<List<String>> result = Result.ok(data);

            assertEquals(200, result.getCode());
            assertEquals(3, result.getData().size());
        }
    }

    // ============ ErrorCode 测试 ============

    @Nested
    @DisplayName("ErrorCode 错误码枚举")
    class ErrorCodeTest {

        @Test
        @DisplayName("SUCCESS 的 code=200, message=success")
        void success_shouldHave200() {
            assertEquals(200, ErrorCode.SUCCESS.getCode());
            assertEquals("success", ErrorCode.SUCCESS.getMessage());
        }

        @Test
        @DisplayName("业务错误码从 1000 开始")
        void businessCodes_shouldStartFrom1000() {
            assertTrue(ErrorCode.USER_NOT_FOUND.getCode() >= 1000);
            assertTrue(ErrorCode.USER_DISABLED.getCode() >= 1000);
            assertTrue(ErrorCode.USERNAME_EXISTS.getCode() >= 1000);
        }

        @Test
        @DisplayName("所有枚举值都有非空 message")
        void allEnums_shouldHaveNonBlankMessage() {
            for (ErrorCode code : ErrorCode.values()) {
                assertNotNull(code.getMessage(), code.name() + " 的 message 不应为 null");
                assertFalse(code.getMessage().isBlank(), code.name() + " 的 message 不应为空");
            }
        }
    }

    // ============ BusinessException 测试 ============

    @Nested
    @DisplayName("BusinessException 业务异常")
    class BusinessExceptionTest {

        @Test
        @DisplayName("用 ErrorCode 枚举构造 — 推荐方式")
        void constructor_withErrorCode_shouldSetCodeAndMessage() {
            BusinessException ex = new BusinessException(ErrorCode.USER_NOT_FOUND);

            assertEquals(1001, ex.getCode());
            assertEquals("用户不存在", ex.getMessage());
        }

        @Test
        @DisplayName("用 int+String 构造 — 灵活方式")
        void constructor_withCodeAndMessage_shouldWork() {
            BusinessException ex = new BusinessException(1099, "自定义错误");

            assertEquals(1099, ex.getCode());
            assertEquals("自定义错误", ex.getMessage());
        }

        @Test
        @DisplayName("继承 RuntimeException — 是非检查异常")
        void shouldExtendRuntimeException() {
            BusinessException ex = new BusinessException(ErrorCode.USER_NOT_FOUND);
            assertInstanceOf(RuntimeException.class, ex);
        }

        @Test
        @DisplayName("不需要 throws 声明 — 编译器不强制")
        void noThrowsDeclarationNeeded() {
            // 验证 BusinessException 是 unchecked exception（RuntimeException 子类）
            // 如果是 checked exception（继承 Exception），编译器会强制要求 throws
            BusinessException ex = assertThrows(BusinessException.class, () -> {
                throw new BusinessException(ErrorCode.USER_DISABLED);
            });
            assertEquals(1002, ex.getCode());
        }
    }

    // ============ PageResult 测试 ============

    @Nested
    @DisplayName("PageResult 分页响应体")
    class PageResultTest {

        @Test
        @DisplayName("of() — 静态工厂方法正确设置字段")
        void of_shouldSetAllFields() {
            List<String> list = List.of("a", "b");
            PageResult<String> page = PageResult.of(list, 100, 1, 20);

            assertEquals(2, page.getList().size());
            assertEquals(100, page.getTotal());
            assertEquals(1, page.getPage());
            assertEquals(20, page.getSize());
        }

        @Test
        @DisplayName("getTotalPages() — 总页数计算正确（整除）")
        void totalPages_exactDivision() {
            PageResult<String> page = PageResult.of(List.of(), 100, 1, 20);
            assertEquals(5, page.getTotalPages()); // 100 / 20 = 5
        }

        @Test
        @DisplayName("getTotalPages() — 总页数计算正确（有余数向上取整）")
        void totalPages_withRemainder_shouldRoundUp() {
            PageResult<String> page = PageResult.of(List.of(), 101, 1, 20);
            assertEquals(6, page.getTotalPages()); // 101 / 20 = 5.05 → 6
        }

        @Test
        @DisplayName("getTotalPages() — 0 条记录返回 0 页")
        void totalPages_zeroRecords_shouldReturnZero() {
            PageResult<String> page = PageResult.of(List.of(), 0, 1, 20);
            assertEquals(0, page.getTotalPages());
        }
    }
}
