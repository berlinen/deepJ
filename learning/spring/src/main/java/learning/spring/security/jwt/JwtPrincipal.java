package learning.spring.security.jwt;

import java.time.Instant;
import java.util.List;

/**
 * 从 JWT 中解析出的认证主体。
 */
public record JwtPrincipal(
        String username,
        List<String> authorities,
        JwtTokenType tokenType,
        Instant expiresAt) {
}
