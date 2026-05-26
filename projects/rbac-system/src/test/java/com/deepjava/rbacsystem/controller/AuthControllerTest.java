package com.deepjava.rbacsystem.controller;

import com.deepjava.rbacsystem.dto.LoginRequest;
import com.deepjava.rbacsystem.dto.RefreshRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * AuthController 集成测试 — 验证登录、刷新 Token、退出的完整链路
 *
 * <h3>学习要点</h3>
 * <p><b>1. MockMvc 测试 Controller</b><br>
 * MockMvc 模拟 HTTP 请求，不需要启动真实服务器，但会加载 Spring MVC 层。<br>
 * 比 @WebMvcTest 更重（加载完整上下文），但能验证 Filter 链 + Controller 的协作。</p>
 *
 * <p><b>2. 测试策略</b><br>
 * - 登录成功 → 200 + accessToken + refreshToken<br>
 * - 登录失败（错误密码）→ 200 + code=1005<br>
 * - 登录失败（用户不存在）→ 200 + code=1005（统一错误信息防枚举）<br>
 * - 刷新 Token → 200 + 新 Token<br>
 * - 刷新 Token（无效）→ 200 + code=401<br>
 * - 带 Token 访问受保护接口 → 200<br>
 * - 不带 Token 访问受保护接口 → 401</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Nested
    @DisplayName("登录接口")
    class LoginTests {

        @Test
        @DisplayName("admin 登录成功，返回双 Token")
        void login_success() throws Exception {
            LoginRequest request = new LoginRequest();
            request.setUsername("admin");
            request.setPassword("admin123");

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                    .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                    .andExpect(jsonPath("$.data.expiresIn").value(900));
        }

        @Test
        @DisplayName("错误密码登录失败，返回 code=1005")
        void login_wrongPassword() throws Exception {
            LoginRequest request = new LoginRequest();
            request.setUsername("admin");
            request.setPassword("wrongpassword");

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(1005))
                    .andExpect(jsonPath("$.data").isEmpty());
        }

        @Test
        @DisplayName("不存在用户登录失败，返回 code=1005（防用户名枚举）")
        void login_userNotFound() throws Exception {
            LoginRequest request = new LoginRequest();
            request.setUsername("nonexistent");
            request.setPassword("anypassword");

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(1005));
        }

        @Test
        @DisplayName("zhangsan 登录成功")
        void login_zhangsan() throws Exception {
            LoginRequest request = new LoginRequest();
            request.setUsername("zhangsan");
            request.setPassword("user123");

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.accessToken").isNotEmpty());
        }
    }

    @Nested
    @DisplayName("Token 认证链路")
    class TokenAuthTests {

        @Test
        @DisplayName("不带 Token 访问非 auth 接口返回 401")
        void accessWithoutToken_returns401() throws Exception {
            // 访问一个非 /api/v1/auth/** 的接口，应该返回 401
            mockMvc.perform(post("/api/v1/some-protected-endpoint"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("带有效 Token 访问受保护接口返回 200")
        void accessWithValidToken_returns200() throws Exception {
            // 先登录获取 Token
            LoginRequest loginRequest = new LoginRequest();
            loginRequest.setUsername("admin");
            loginRequest.setPassword("admin123");

            String loginResponse = mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(loginRequest)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();

            // 从响应中提取 accessToken
            String accessToken = objectMapper.readTree(loginResponse)
                    .path("data").path("accessToken").asText();

            // 用 Token 访问受保护接口（logout）
            mockMvc.perform(post("/api/v1/auth/logout")
                            .header("Authorization", "Bearer " + accessToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }
    }

    @Nested
    @DisplayName("刷新 Token")
    class RefreshTests {

        @Test
        @DisplayName("用有效 Refresh Token 刷新成功")
        void refresh_success() throws Exception {
            // 先登录
            LoginRequest loginRequest = new LoginRequest();
            loginRequest.setUsername("admin");
            loginRequest.setPassword("admin123");

            String loginResponse = mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(loginRequest)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();

            String refreshToken = objectMapper.readTree(loginResponse)
                    .path("data").path("refreshToken").asText();

            // 刷新 Token
            RefreshRequest refreshRequest = new RefreshRequest();
            refreshRequest.setRefreshToken(refreshToken);

            mockMvc.perform(post("/api/v1/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(refreshRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.accessToken").isNotEmpty());
        }

        @Test
        @DisplayName("用无效 Refresh Token 刷新失败")
        void refresh_invalidToken() throws Exception {
            RefreshRequest refreshRequest = new RefreshRequest();
            refreshRequest.setRefreshToken("invalid-refresh-token");

            mockMvc.perform(post("/api/v1/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(refreshRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(401));
        }
    }
}
