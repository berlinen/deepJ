package com.deepjava.rbacsystem.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * JWT 工具类 — Token 生成、解析、验证的核心组件
 *
 * <h3>学习要点</h3>
 * <p><b>1. JWT 结构（Header.Payload.Signature）</b><br>
 * - Header：算法类型（HS256）+ Token 类型（JWT），Base64 编码<br>
 * - Payload：自定义声明（sub=userId, username, roles, type, iat, exp），Base64 编码<br>
 * - Signature：Header + Payload 用密钥签名，防篡改<br>
 * 面试追问：JWT 能防篡改但不能加密，不要在 Payload 里放密码等敏感信息。</p>
 *
 * <p><b>2. 双 Token 机制</b><br>
 * - Access Token：短期（15 分钟），包含用户信息，每次请求携带<br>
 * - Refresh Token：长期（7 天），仅是一个随机 UUID，存 Redis，用于刷新 Access Token<br>
 * 为什么不把 Refresh Token 也做成 JWT？→ Refresh Token 需要能主动失效（踢人下线），
 * 存 Redis 可以直接删除。JWT 一旦签发无法撤回。</p>
 *
 * <p><b>3. 签名密钥</b><br>
 * - 开发环境用配置文件中的默认密钥<br>
 * - 生产环境通过环境变量 {@code JWT_SECRET} 注入，不能硬编码<br>
 * - 密钥长度必须 ≥ 256 bits（32 字节），HS256 要求<br>
 * - Keys.hmacShaKeyFor() 把字节数组转为 SecretKey 对象</p>
 *
 * <p><b>4. 面试追问：JWT vs Session 的核心差异</b><br>
 * - JWT 无状态：服务端不存储会话，易水平扩展<br>
 * - JWT 自包含：Token 中有用户信息，不用每次查 DB<br>
 * - JWT 不可撤回：签发后无法主动失效（除非加黑名单）<br>
 * - Session 可控：服务端可随时销毁会话，但扩展需共享存储</p>
 */
@Component
public class JwtUtils {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token-expire:900}")
    private long accessTokenExpire;

    @Value("${jwt.refresh-token-expire:604800}")
    private long refreshTokenExpire;

    /**
     * 生成 Access Token — 包含用户信息的短期 JWT
     *
     * <p>Token 内容：<br>
     * - sub (subject)：用户 ID，JWT 标准声明<br>
     * - username：用户名，自定义声明<br>
     * - roles：角色列表，自定义声明，用于构建 GrantedAuthority<br>
     * - type："access"，区分 Access Token 和其他类型<br>
     * - iat (issuedAt)：签发时间<br>
     * - exp (expiration)：过期时间</p>
     *
     * @param userId   用户 ID
     * @param username 用户名
     * @param roles    角色编码列表（如 ["ROLE_ADMIN"]）
     * @return 签名后的 JWT 字符串
     */
    public String generateAccessToken(Long userId, String username, List<String> roles) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("roles", roles)
                .claim("type", "access")
                .issuedAt(now)
                .expiration(new Date(now.getTime() + accessTokenExpire * 1000))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * 生成 Refresh Token — 随机 UUID，不含用户信息
     *
     * <p>为什么不做成 JWT？<br>
     * Refresh Token 的核心需求是"可控失效"（踢人下线、修改密码后失效）。
     * UUID 存 Redis，删掉就失效；JWT 签发后无法撤回。</p>
     *
     * @return 32 位十六进制随机字符串
     */
    public String generateRefreshToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 解析 Token — 提取 Payload 中的声明
     *
     * <p>解析流程：验证签名 → 检查过期时间 → 返回 Claims<br>
     * 如果签名不匹配或 Token 过期，抛出 JwtException。</p>
     *
     * @param token JWT 字符串
     * @return Claims 对象，包含所有声明
     * @throws JwtException Token 无效或过期
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 验证 Token 是否有效
     *
     * <p>有效 = 签名正确 + 未过期。不会抛异常，返回 boolean。<br>
     * 用于 JwtAuthenticationFilter 中判断是否需要构建认证对象。</p>
     *
     * @param token JWT 字符串
     * @return true=有效，false=无效或过期
     */
    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 从 Token 中提取用户 ID
     *
     * @param token JWT 字符串
     * @return 用户 ID
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = parseToken(token);
        return Long.valueOf(claims.getSubject());
    }

    /**
     * 获取 Access Token 过期时间（秒）
     */
    public long getAccessTokenExpire() {
        return accessTokenExpire;
    }

    /**
     * 获取 Refresh Token 过期时间（秒）
     */
    public long getRefreshTokenExpire() {
        return refreshTokenExpire;
    }

    /**
     * 构建签名密钥
     * <p>从配置的 secret 字符串派生 HMAC-SHA 密钥。<br>
     * 密钥长度必须 ≥ 32 字节（256 bits），否则 Keys.hmacShaKeyFor() 会抛异常。<br>
     * 面试追问：为什么不用 RSA 非对称加密？→ HS256 简单高效，单体应用够用；
     * 微服务场景下用 RS256，公钥分发验证、私钥签发，更安全。</p>
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
