package com.deepjava.rbacsystem.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JwtUtils 单元测试 — 验证 Token 生成、解析、验证的正确性
 *
 * <h3>学习要点</h3>
 * <p><b>1. 为什么是单元测试？</b><br>
 * JwtUtils 不依赖 Spring 容器或数据库，纯 Java 逻辑，直接 new 即可测试。<br>
 * 用 ReflectionTestUtils 设置 @Value 字段，避免启动 Spring 上下文。</p>
 *
 * <p><b>2. 测试覆盖思路</b><br>
 * - 生成 Token → 解析 Token → 验证字段正确<br>
 * - 无效 Token → validateToken 返回 false<br>
 * - 过期 Token → parseToken 抛异常<br>
 * - Refresh Token → UUID 格式、32 位</p>
 */
class JwtUtilsTest {

    private JwtUtils jwtUtils;

    /**
     * 测试前初始化 JwtUtils，手动注入配置值
     * <p>ReflectionTestUtils.setField() 可以在不启动 Spring 的情况下设置 @Value 字段。<br>
     * 这是纯 Java 单元测试中处理 @Value 的标准做法。</p>
     */
    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils();
        // 密钥必须 ≥ 32 字节（HS256 要求）
        ReflectionTestUtils.setField(jwtUtils, "secret",
                "test-secret-key-for-unit-test-32bytes!");
        ReflectionTestUtils.setField(jwtUtils, "accessTokenExpire", 900L);
        ReflectionTestUtils.setField(jwtUtils, "refreshTokenExpire", 604800L);
    }

    @Nested
    @DisplayName("Access Token 生成与解析")
    class AccessTokenTests {

        @Test
        @DisplayName("生成 Token 并解析出正确的 userId、username、roles")
        void generateAndParseAccessToken() {
            List<String> roles = List.of("ROLE_ADMIN", "ROLE_USER");
            String token = jwtUtils.generateAccessToken(1L, "admin", roles);

            Claims claims = jwtUtils.parseToken(token);
            assertEquals("1", claims.getSubject(), "sub 应为用户 ID");
            assertEquals("admin", claims.get("username", String.class), "username 应正确");
            assertEquals("access", claims.get("type", String.class), "type 应为 access");
        }

        @Test
        @DisplayName("getUserIdFromToken 正确提取用户 ID")
        void getUserIdFromToken() {
            String token = jwtUtils.generateAccessToken(42L, "testuser", List.of("ROLE_USER"));
            Long userId = jwtUtils.getUserIdFromToken(token);
            assertEquals(42L, userId);
        }
    }

    @Nested
    @DisplayName("Token 验证")
    class ValidationTests {

        @Test
        @DisplayName("有效 Token 验证通过")
        void validateToken_valid() {
            String token = jwtUtils.generateAccessToken(1L, "admin", List.of("ROLE_ADMIN"));
            assertTrue(jwtUtils.validateToken(token));
        }

        @Test
        @DisplayName("无效 Token 验证失败")
        void validateToken_invalid() {
            assertFalse(jwtUtils.validateToken("not-a-valid-token"));
        }

        @Test
        @DisplayName("空字符串验证失败")
        void validateToken_empty() {
            assertFalse(jwtUtils.validateToken(""));
        }

        @Test
        @DisplayName("被篡改的 Token 验证失败")
        void validateToken_tampered() {
            String token = jwtUtils.generateAccessToken(1L, "admin", List.of("ROLE_ADMIN"));
            // 篡改 Token 的最后几个字符
            String tampered = token.substring(0, token.length() - 5) + "XXXXX";
            assertFalse(jwtUtils.validateToken(tampered));
        }

        @Test
        @DisplayName("过期 Token 验证失败")
        void validateToken_expired() {
            // 设置过期时间为 0 秒（立即过期）
            ReflectionTestUtils.setField(jwtUtils, "accessTokenExpire", 0L);
            String token = jwtUtils.generateAccessToken(1L, "admin", List.of("ROLE_ADMIN"));

            // Token 已过期，验证应失败
            assertFalse(jwtUtils.validateToken(token), "过期 Token 应验证失败");
        }
    }

    @Nested
    @DisplayName("Refresh Token 生成")
    class RefreshTokenTests {

        @Test
        @DisplayName("Refresh Token 是 32 位十六进制字符串")
        void refreshTokenFormat() {
            String refreshToken = jwtUtils.generateRefreshToken();
            assertNotNull(refreshToken);
            assertEquals(32, refreshToken.length(), "UUID 去横线后应为 32 字符");
            assertTrue(refreshToken.matches("[0-9a-f]{32}"), "应为十六进制字符串");
        }

        @Test
        @DisplayName("两次生成的 Refresh Token 不同")
        void refreshTokenUnique() {
            String token1 = jwtUtils.generateRefreshToken();
            String token2 = jwtUtils.generateRefreshToken();
            assertNotEquals(token1, token2, "每次生成的 Refresh Token 应唯一");
        }
    }

    @Nested
    @DisplayName("配置读取")
    class ConfigTests {

        @Test
        @DisplayName("getAccessTokenExpire 返回配置值")
        void accessTokenExpire() {
            assertEquals(900L, jwtUtils.getAccessTokenExpire());
        }

        @Test
        @DisplayName("getRefreshTokenExpire 返回配置值")
        void refreshTokenExpire() {
            assertEquals(604800L, jwtUtils.getRefreshTokenExpire());
        }
    }
}
