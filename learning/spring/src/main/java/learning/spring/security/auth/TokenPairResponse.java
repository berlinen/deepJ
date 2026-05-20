package learning.spring.security.auth;

public record TokenPairResponse(String accessToken, String refreshToken, String tokenType) {
}
