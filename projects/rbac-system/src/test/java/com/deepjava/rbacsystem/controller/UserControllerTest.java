package com.deepjava.rbacsystem.controller;

import com.deepjava.rbacsystem.dto.LoginRequest;
import com.deepjava.rbacsystem.dto.UserCreateRequest;
import com.deepjava.rbacsystem.dto.UserUpdateRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * UserController 集成测试 — 验证用户 CRUD、权限控制、参数校验的完整链路
 *
 * <h3>学习要点</h3>
 *
 * <p><b>1. 为什么用集成测试而不是单元测试？</b><br>
 * UserController 涉及：JWT 过滤器、@PreAuthorize AOP、Service 层、MyBatis-Plus、H2。<br>
 * 单元测试需要 Mock 太多层，集成测试直接验证真实的链路协作，更有价值。<br>
 * 本项目用 @SpringBootTest + @AutoConfigureMockMvc，加载真实 Spring 上下文，用 H2 内存库。</p>
 *
 * <p><b>2. 测试前先登录获取 JWT Token</b><br>
 * {@code @BeforeEach} 中登录 admin 获取 adminToken，登录 zhangsan 获取 zhangsanToken。<br>
 * 后续测试用 Authorization 头携带 Token。</p>
 *
 * <p><b>3. @Transactional 在测试中的作用</b><br>
 * 每个测试方法执行后，Spring 自动回滚事务，保证测试间不相互干扰（"创建用户"测试不影响"列表查询"测试）。<br>
 * 注意：@BeforeEach 的 @Transactional 事务与测试方法的事务是同一个（方法级事务传播）。</p>
 *
 * <p><b>4. 测试覆盖维度</b>
 * <ul>
 *   <li>认证维度：无 Token / 有效 Token / 无效 Token</li>
 *   <li>授权维度：有权限用户 / 无权限用户</li>
 *   <li>业务维度：正常流程 / 边界条件 / 错误输入</li>
 * </ul>
 * </p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
@DisplayName("用户管理 API 集成测试")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String adminToken;
    private String zhangsanToken;

    /**
     * 每个测试前登录获取 JWT Token
     */
    @BeforeEach
    void setUp() throws Exception {
        adminToken = login("admin", "admin123");
        zhangsanToken = login("zhangsan", "user123");
    }

    // ===================== 用户列表 =====================

    @Nested
    @DisplayName("GET /api/v1/users — 用户列表")
    class ListUsersTests {

        @Test
        @DisplayName("admin 有 user:list 权限，返回 200 + 分页数据")
        void admin_canListUsers() throws Exception {
            mockMvc.perform(get("/api/v1/users")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.list").isArray())
                    .andExpect(jsonPath("$.data.total").isNumber())
                    .andExpect(jsonPath("$.data.page").value(1))
                    .andExpect(jsonPath("$.data.size").value(20));
        }

        @Test
        @DisplayName("zhangsan 也有 user:list 权限，可以查看列表")
        void zhangsan_canListUsers() throws Exception {
            mockMvc.perform(get("/api/v1/users")
                            .header("Authorization", "Bearer " + zhangsanToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("无 Token，返回 401 未认证")
        void noToken_returns401() throws Exception {
            mockMvc.perform(get("/api/v1/users"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("分页参数：page=2&size=5，返回正确分页信息")
        void admin_listUsers_withPagination() throws Exception {
            mockMvc.perform(get("/api/v1/users")
                            .param("page", "2")
                            .param("size", "5")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.page").value(2))
                    .andExpect(jsonPath("$.data.size").value(5));
        }
    }

    // ===================== 创建用户 =====================

    @Nested
    @DisplayName("POST /api/v1/users — 创建用户")
    class CreateUserTests {

        @Test
        @DisplayName("admin 创建用户成功，返回新用户 ID")
        void admin_createUser_success() throws Exception {
            UserCreateRequest req = new UserCreateRequest();
            req.setUsername("newuser001");
            req.setPassword("password123");
            req.setNickname("新用户");
            req.setEmail("newuser@test.com");

            mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isNumber());
        }

        @Test
        @DisplayName("zhangsan 无 user:create 权限，返回 403")
        void zhangsan_createUser_forbidden() throws Exception {
            UserCreateRequest req = new UserCreateRequest();
            req.setUsername("newuser002");
            req.setPassword("password123");

            mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + zhangsanToken))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("参数校验：用户名为空，返回 HTTP 400")
        void createUser_blankUsername_returns400() throws Exception {
            UserCreateRequest req = new UserCreateRequest();
            req.setUsername("");
            req.setPassword("password123");

            mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isBadRequest());  // GlobalExceptionHandler 返回 HTTP 400
        }

        @Test
        @DisplayName("参数校验：密码少于 6 位，返回 HTTP 400")
        void createUser_shortPassword_returns400() throws Exception {
            UserCreateRequest req = new UserCreateRequest();
            req.setUsername("validuser");
            req.setPassword("123");

            mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("用户名重复，返回 1003 错误码")
        void createUser_duplicateUsername() throws Exception {
            UserCreateRequest req = new UserCreateRequest();
            req.setUsername("admin"); // 已存在
            req.setPassword("password123");

            mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(1003));
        }
    }

    // ===================== 更新用户 =====================

    @Nested
    @DisplayName("PUT /api/v1/users/{id} — 更新用户")
    class UpdateUserTests {

        @Test
        @DisplayName("admin 更新用户成功，返回 200")
        void admin_updateUser_success() throws Exception {
            UserUpdateRequest req = new UserUpdateRequest();
            req.setNickname("更新后昵称");

            mockMvc.perform(put("/api/v1/users/2")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("zhangsan 无 user:update 权限，返回 403")
        void zhangsan_updateUser_forbidden() throws Exception {
            UserUpdateRequest req = new UserUpdateRequest();
            req.setNickname("尝试修改");

            mockMvc.perform(put("/api/v1/users/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + zhangsanToken))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("更新不存在的用户，返回 1001 错误码")
        void updateUser_notFound() throws Exception {
            UserUpdateRequest req = new UserUpdateRequest();
            req.setNickname("不存在的用户");

            mockMvc.perform(put("/api/v1/users/99999")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(1001));
        }
    }

    // ===================== 删除用户 =====================

    @Nested
    @DisplayName("DELETE /api/v1/users/{id} — 删除用户")
    class DeleteUserTests {

        @Test
        @DisplayName("admin 删除用户成功，返回 200")
        void admin_deleteUser_success() throws Exception {
            mockMvc.perform(delete("/api/v1/users/2")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("zhangsan 无 user:delete 权限，返回 403")
        void zhangsan_deleteUser_forbidden() throws Exception {
            mockMvc.perform(delete("/api/v1/users/2")
                            .header("Authorization", "Bearer " + zhangsanToken))
                    .andExpect(status().isForbidden());
        }
    }

    // ===================== 辅助方法 =====================

    /**
     * 辅助方法：登录并提取 accessToken
     *
     * <p>测试辅助方法用 private 修饰，不被 JUnit 识别为测试方法。<br>
     * 将登录逻辑封装在此处，避免每个测试方法重复写登录代码。</p>
     */
    private String login(String username, String password) throws Exception {
        LoginRequest req = new LoginRequest();
        req.setUsername(username);
        req.setPassword(password);

        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // 从 JSON 响应中提取 accessToken
        return objectMapper.readTree(response)
                .path("data")
                .path("accessToken")
                .asText();
    }
}
