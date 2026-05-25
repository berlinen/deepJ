package learning.spring.security.jwt;

/**
 * JWT 无效、过期或签名不匹配时抛出的业务异常。
 */
public class JwtValidationException extends RuntimeException {

    public JwtValidationException(String message) {
        super(message);
    }

    public JwtValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
