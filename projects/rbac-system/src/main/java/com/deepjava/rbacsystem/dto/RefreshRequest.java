package com.deepjava.rbacsystem.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 刷新 Token 请求 DTO
 *
 * <p>学习要点：<br>
 * - 只需要 refreshToken，不需要 accessToken（accessToken 已过期才来刷新）<br>
 * - 刷新流程：验证 refreshToken 是否在 Redis 中有效 → 生成新 accessToken</p>
 */
@Data
public class RefreshRequest {

    @NotBlank(message = "refreshToken 不能为空")
    private String refreshToken;
}
