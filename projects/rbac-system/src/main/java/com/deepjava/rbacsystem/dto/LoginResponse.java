package com.deepjava.rbacsystem.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录响应 DTO — 登录成功后返回双 Token
 *
 * <p>学习要点：<br>
 * - accessToken：短期 JWT（15 分钟），每次请求携带<br>
 * - refreshToken：长期 UUID（7 天），仅用于刷新 Access Token<br>
 * - tokenType："Bearer"，告诉前端如何使用 Token（Authorization: Bearer xxx）<br>
 * - expiresIn：Access Token 剩余有效时间（秒），前端据此判断何时刷新</p>
 */
@Data
@AllArgsConstructor
public class LoginResponse {

    /** Access Token — JWT 格式，包含用户 ID/用户名/角色 */
    private String accessToken;

    /** Refresh Token — UUID 格式，存 Redis，用于刷新 Access Token */
    private String refreshToken;

    /** Token 类型，固定 "Bearer" */
    private String tokenType;

    /** Access Token 有效时间（秒） */
    private long expiresIn;
}
