package learning.spring.security.jwt;

/**
 * JWT 类型：访问令牌用于接口访问，刷新令牌只用于换取新的访问令牌。
 */
public enum JwtTokenType {
    ACCESS,
    REFRESH
}
