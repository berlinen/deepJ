package learning.spring.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

class JwtTokenServiceTest {

    private final JwtTokenService jwtTokenService = new JwtTokenService(
            new ObjectMapper(),
            "test-secret-key-for-deepjava-jwt-32-bytes",
            Duration.ofMinutes(15),
            Duration.ofDays(7));

    @Test
    void createAccessTokenCanBeParsedIntoPrincipal() {
        Instant issuedAt = Instant.parse("2026-05-20T10:00:00Z");

        String token = jwtTokenService.createAccessToken("admin", List.of("USER_READ", "ROLE_ADMIN"), issuedAt);

        JwtPrincipal principal = jwtTokenService.parseAndValidate(token, issuedAt.plusSeconds(1));
        assertThat(principal.username()).isEqualTo("admin");
        assertThat(principal.authorities()).containsExactly("USER_READ", "ROLE_ADMIN");
        assertThat(principal.tokenType()).isEqualTo(JwtTokenType.ACCESS);
        assertThat(principal.expiresAt()).isEqualTo(issuedAt.plus(Duration.ofMinutes(15)));
    }

    @Test
    void parseRejectsExpiredToken() {
        Instant issuedAt = Instant.parse("2026-05-20T10:00:00Z");
        String token = jwtTokenService.createAccessToken("admin", List.of("USER_READ"), issuedAt);

        assertThatThrownBy(() -> jwtTokenService.parseAndValidate(token, issuedAt.plus(Duration.ofMinutes(16))))
                .isInstanceOf(JwtValidationException.class)
                .hasMessage("jwt is expired");
    }

    @Test
    void parseRejectsTamperedToken() {
        Instant issuedAt = Instant.parse("2026-05-20T10:00:00Z");
        String token = jwtTokenService.createAccessToken("admin", List.of("USER_READ"), issuedAt);
        String tampered = token.substring(0, token.length() - 1) + "x";

        assertThatThrownBy(() -> jwtTokenService.parseAndValidate(tampered, issuedAt.plusSeconds(1)))
                .isInstanceOf(JwtValidationException.class)
                .hasMessage("jwt signature is invalid");
    }
}
