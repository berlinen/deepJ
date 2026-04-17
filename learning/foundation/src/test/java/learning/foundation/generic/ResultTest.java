package learning.foundation.generic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Result 响应封装契约")
class ResultTest {

    @Test
    void success_should_set_code_message_and_data() {
        Result<String> result = Result.success("ok");

        assertEquals(0, result.getCode());
        assertEquals("success", result.getMessage());
        assertEquals("ok", result.getData());
    }

    @Test
    void fail_should_set_code_message_and_null_data() {
        Result<Object> result = Result.fail(1001, "bad request");

        assertEquals(1001, result.getCode());
        assertEquals("bad request", result.getMessage());
        assertNull(result.getData());
    }

    @Test
    void fail_with_code_zero_should_throw() {
        assertThrows(IllegalArgumentException.class, () -> Result.fail(0, "x"));
    }

    @Test
    void fail_with_null_message_should_throw() {
        assertThrows(NullPointerException.class, () -> Result.fail(1001, null));
    }

    @Test
    void fail_with_blank_message_should_throw() {
        assertThrows(IllegalArgumentException.class, () -> Result.fail(1001, "  "));
    }
}

