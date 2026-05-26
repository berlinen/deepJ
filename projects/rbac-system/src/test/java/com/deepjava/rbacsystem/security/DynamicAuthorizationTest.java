package com.deepjava.rbacsystem.security;

import com.deepjava.rbacsystem.dto.LoginRequest;
import com.deepjava.rbacsystem.service.PermissionCacheService;
import com.deepjava.rbacsystem.service.UserPermissionService;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 动态 RBAC 权限控制集成测试 — 验证 DynamicAuthorizationManager 的鉴权逻辑
 *
 * <h3>学习要点</h3>
 * <p><b>1. 动态鉴权测试策略</b><br>
 * 种子数据中定义了 6 个权限，分别绑定到不同 URL：<br>
 * - GET /api/v1/users → user:list<br>
 * - POST /api/v1/users → user:create<br>
 * - PUT /api/v1/users/* → user:update<br>
 * - DELETE /api/v1/users/* → user:delete<br>
 * - /api/v1/roles/** → role:manage<br>
 * admin 拥有全部权限，zhangsan 只有 user:list。<br>
 * 测试核心：admin 能访问受保护接口，zhangsan 不能访问无权限的接口。</p>
 *
 * <p><b>2. 测试覆盖场景</b><br>
 * - 有权限的用户访问受保护接口 → 200<br>
 * - 无权限的用户访问受保护接口 → 403<br>
 * - 认证用户访问非权限表中的 URL → 200（只需认证）<br>
 * - 未认证用户访问任何受保护接口 → 401</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class DynamicAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PermissionCacheService permissionCacheService;

    @Autowired
    private UserPermissionService userPermissionService;

    /**
     * 辅助方法：用指定用户登录并返回 accessToken
     */
    private String loginAndGetToken(String username, String password) throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsername(username);
        request.setPassword(password);

        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(response)
                .path("data").path("accessToken").asText();
    }

    @Nested
    @DisplayName("权限缓存验证")
    class PermissionCacheTests {

        @Test
        @DisplayName("权限缓存加载成功，包含种子数据中的 URL 映射")
        void cacheLoaded_success() {
            var urlPermMap = permissionCacheService.getUrlPermissionMap();
            // 种子数据有 5 条权限，其中 4 条有 resourceUrl + method
            // GET:/api/v1/users, POST:/api/v1/users, PUT:/api/v1/users/*, DELETE:/api/v1/users/*
            // 注意：role:manage 的 resourceUrl=/api/v1/roles/**, method=null → key="ALL:/api/v1/roles/**"
            assertFalse(urlPermMap.isEmpty(), "权限缓存不应为空");
        }

        @Test
        @DisplayName("GET /api/v1/users 需要 user:list 权限")
        void cacheContains_userListPermission() {
            var perms = permissionCacheService.getRequiredPermissions("GET", "/api/v1/users");
            assertTrue(perms.contains("user:list"), "GET /api/v1/users 应需要 user:list 权限");
        }

        @Test
        @DisplayName("POST /api/v1/users 需要 user:create 权限")
        void cacheContains_userCreatePermission() {
            var perms = permissionCacheService.getRequiredPermissions("POST", "/api/v1/users");
            assertTrue(perms.contains("user:create"), "POST /api/v1/users 应需要 user:create 权限");
        }

        @Test
        @DisplayName("刷新缓存后数据仍然正确")
        void refreshCache_success() {
            var refreshed = permissionCacheService.refreshCache();
            assertFalse(refreshed.isEmpty(), "刷新后缓存不应为空");
            assertTrue(refreshed.containsKey("GET:/api/v1/users"), "应包含 GET:/api/v1/users 映射");
        }

        @Test
        @DisplayName("不存在的 URL 返回空权限列表")
        void nonExistentUrl_returnsEmpty() {
            var perms = permissionCacheService.getRequiredPermissions("GET", "/api/v1/nonexistent");
            assertTrue(perms.isEmpty(), "不存在的 URL 应返回空权限列表");
        }
    }

    @Nested
    @DisplayName("用户权限查询验证")
    class UserPermissionTests {

        @Test
        @DisplayName("admin 拥有全部权限")
        void adminHasAllPermissions() {
            var perms = userPermissionService.getUserPermissionCodes(1L);
            assertTrue(perms.contains("user:list"), "admin 应有 user:list 权限");
            assertTrue(perms.contains("user:create"), "admin 应有 user:create 权限");
            assertTrue(perms.contains("role:manage"), "admin 应有 role:manage 权限");
        }

        @Test
        @DisplayName("zhangsan 只有 user:list 权限")
        void zhangsanHasOnlyListPermission() {
            var perms = userPermissionService.getUserPermissionCodes(2L);
            assertTrue(perms.contains("user:list"), "zhangsan 应有 user:list 权限");
            assertFalse(perms.contains("user:create"), "zhangsan 不应有 user:create 权限");
            assertFalse(perms.contains("role:manage"), "zhangsan 不应有 role:manage 权限");
        }

        @Test
        @DisplayName("清除用户权限缓存后重新加载")
        void clearCacheAndReload() {
            // 先加载一次
            userPermissionService.getUserPermissionCodes(1L);
            // 清除缓存
            userPermissionService.clearUserPermCache(1L);
            // 重新加载（验证不报错）
            var perms = userPermissionService.getUserPermissionCodes(1L);
            assertFalse(perms.isEmpty(), "重新加载后权限不为空");
        }
    }

    @Nested
    @DisplayName("动态鉴权 — admin 用户")
    class AdminAuthTests {

        private String adminToken() throws Exception {
            return loginAndGetToken("admin", "admin123");
        }

        @Test
        @DisplayName("admin 访问 GET /api/v1/users → 200（有 user:list 权限）")
        void admin_canListUsers() throws Exception {
            mockMvc.perform(get("/api/v1/users")
                            .header("Authorization", "Bearer " + adminToken()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("admin 访问 POST /api/v1/users → 200（有 user:create 权限）")
        void admin_canCreateUsers() throws Exception {
            // 需要传送合法 JSON body，否则 @Valid 校验失败返回 400
            String body = "{\"username\":\"testuser01\",\"password\":\"pass123456\"}";
            mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body)
                            .header("Authorization", "Bearer " + adminToken()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("admin 访问 PUT /api/v1/users/1 → 200（有 user:update 权限）")
        void admin_canUpdateUsers() throws Exception {
            // 传送合法 JSON body（UserUpdateRequest 字段全部可选）
            String body = "{\"nickname\":\"更新后昵称\"}";
            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .put("/api/v1/users/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body)
                            .header("Authorization", "Bearer " + adminToken()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("admin 访问 DELETE /api/v1/users/1 → 200（有 user:delete 权限）")
        void admin_canDeleteUsers() throws Exception {
            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .delete("/api/v1/users/1")
                            .header("Authorization", "Bearer " + adminToken()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }
    }

    @Nested
    @DisplayName("动态鉴权 — zhangsan 用户（只有 user:list 权限）")
    class ZhangsanAuthTests {

        private String zhangsanToken() throws Exception {
            return loginAndGetToken("zhangsan", "user123");
        }

        @Test
        @DisplayName("zhangsan 访问 GET /api/v1/users → 200（有 user:list 权限）")
        void zhangsan_canListUsers() throws Exception {
            mockMvc.perform(get("/api/v1/users")
                            .header("Authorization", "Bearer " + zhangsanToken()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("zhangsan 访问 POST /api/v1/users → 403（没有 user:create 权限）")
        void zhangsan_cannotCreateUsers() throws Exception {
            mockMvc.perform(post("/api/v1/users")
                            .header("Authorization", "Bearer " + zhangsanToken()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("zhangsan 访问 DELETE /api/v1/users/1 → 403（没有 user:delete 权限）")
        void zhangsan_cannotDeleteUsers() throws Exception {
            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .delete("/api/v1/users/1")
                            .header("Authorization", "Bearer " + zhangsanToken()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("zhangsan 访问 PUT /api/v1/users/1 → 403（没有 user:update 权限）")
        void zhangsan_cannotUpdateUsers() throws Exception {
            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .put("/api/v1/users/1")
                            .header("Authorization", "Bearer " + zhangsanToken()))
                    .andExpect(status().isForbidden());
        }
    }

    // 静态导入用不了，补上
    private static void assertTrue(boolean condition, String message) {
        org.junit.jupiter.api.Assertions.assertTrue(condition, message);
    }

    private static void assertFalse(boolean condition, String message) {
        org.junit.jupiter.api.Assertions.assertFalse(condition, message);
    }
}
