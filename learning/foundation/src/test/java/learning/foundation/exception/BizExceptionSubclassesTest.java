package learning.foundation.exception;

import learning.foundation.contant.MessageEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("BizException 子类：错误码/消息/异常链契约")
class BizExceptionSubclassesTest {

    @Test
    void forbidden_default_code_and_message() {
        ForbiddenException ex = new ForbiddenException();

        assertEquals(MessageEnum.FORBIDDEN.getCode(), ex.getErrorCode());
        assertEquals(MessageEnum.FORBIDDEN.getMessage(), ex.getErrorMessage());
        assertEquals(MessageEnum.FORBIDDEN.getMessage(), ex.getMessage());
        assertEquals(MessageEnum.FORBIDDEN, ex.getError());
    }

    @Test
    void forbidden_override_message_should_take_effect() {
        ForbiddenException ex = new ForbiddenException("custom-forbidden");

        assertEquals(MessageEnum.FORBIDDEN.getCode(), ex.getErrorCode());
        assertEquals("custom-forbidden", ex.getErrorMessage());
        assertEquals("custom-forbidden", ex.getMessage());
    }

    @Test
    void forbidden_with_cause_should_preserve_chain() {
        Throwable root = new RuntimeException("root");
        ForbiddenException ex = new ForbiddenException("custom-forbidden", root);

        assertSame(root, ex.getCause());
        assertEquals("custom-forbidden", ex.getErrorMessage());
        assertEquals("custom-forbidden", ex.getMessage());
    }

    @Test
    void resource_not_found_default_message() {
        ResourceNotFoundException ex = new ResourceNotFoundException();
        assertEquals(MessageEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
        assertEquals(MessageEnum.RESOURCE_NOT_FOUND.getMessage(), ex.getErrorMessage());
    }

    @Test
    void duplicate_default_message() {
        DuplicateException ex = new DuplicateException();
        assertEquals(MessageEnum.DUPLICATE_RESOURCE.getCode(), ex.getErrorCode());
        assertEquals(MessageEnum.DUPLICATE_RESOURCE.getMessage(), ex.getErrorMessage());
    }

    @Test
    void auth_unauthorized_default_message() {
        AuthException ex = new AuthException();
        assertEquals(MessageEnum.AUTH_UNAUTHORIZED.getCode(), ex.getErrorCode());
        assertEquals(MessageEnum.AUTH_UNAUTHORIZED.getMessage(), ex.getErrorMessage());
    }

    @Test
    void auth_token_expired_default_message() {
        AuthException ex = AuthException.tokenExpired();
        assertEquals(MessageEnum.AUTH_TOKEN_EXPIRED.getCode(), ex.getErrorCode());
        assertEquals(MessageEnum.AUTH_TOKEN_EXPIRED.getMessage(), ex.getErrorMessage());
    }

    @Test
    void auth_only_supports_auth_errors() {
        assertThrows(IllegalArgumentException.class, () -> new AuthException(MessageEnum.FORBIDDEN));
    }
}

