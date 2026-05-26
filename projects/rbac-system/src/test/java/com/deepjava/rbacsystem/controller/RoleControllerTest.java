package com.deepjava.rbacsystem.controller;

import com.deepjava.rbacsystem.dto.LoginRequest;
import com.deepjava.rbacsystem.dto.RoleCreateRequest;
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

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * RoleController 集成测试 — 验证角色 CRUD、权限分配、权限控制的完整链路
 *
 * <h3>学习要点</h3>
 *
 * <p><b>测试隔离设计</b>：<br>
 * 每个测试方法在 @Transactional 保护下独立运行，事务结束后回滚。<br>
 * 测试间完全隔离，"创建角色"测试中新增的角色不会出现在其他测试中。</p>
 *
 * <p><b>role:manage 权限测试</b>：<br>
 * data.sql 中：admin 有 role:manage 权限，zhangsan 没有。<br>
 * 所有角色管理接口都需要 role:manage，验证权限拒绝场景。</p>
 *
 * <p><b>权限分配后缓存刷新</b>：<br>
 * assignPermissions 接口会刷新 PermissionCacheService，<br>
 * 测试验证接口正常返回 200，缓存刷新的副作用通过 PermissionCacheTests 验证。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
@DisplayName("角色管理 API 集成测试")
class RoleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String adminToken;
    private String zhangsanToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = login("admin", "admin123");
        zhangsanToken = login("zhangsan", "user123");
    }

    // ===================== 角色列表 =====================

    @Nested
    @DisplayName("GET /api/v1/roles — 角色列表")
    class ListRolesTests {

        @Test
        @DisplayName("admin 有 role:manage 权限，返回 200 + 分页角色数据")
        void admin_canListRoles() throws Exception {
            mockMvc.perform(get("/api/v1/roles")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.list").isArray())
                    .andExpect(jsonPath("$.data.total").isNumber());
        }

        @Test
        @DisplayName("zhangsan 无 role:manage 权限，返回 403")
        void zhangsan_listRoles_forbidden() throws Exception {
            mockMvc.perform(get("/api/v1/roles")
                            .header("Authorization", "Bearer " + zhangsanToken))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("无 Token，返回 401")
        void noToken_returns401() throws Exception {
            mockMvc.perform(get("/api/v1/roles"))
                    .andExpect(status().isUnauthorized());
        }
    }

    // ===================== 角色详情 =====================

    @Nested
    @DisplayName("GET /api/v1/roles/{id} — 角色详情")
    class GetRoleTests {

        @Test
        @DisplayName("admin 查询角色详情，返回角色信息含权限列表")
        void admin_getRole_success() throws Exception {
            mockMvc.perform(get("/api/v1/roles/1")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.id").value(1))
                    .andExpect(jsonPath("$.data.roleCode").value("ROLE_ADMIN"))
                    .andExpect(jsonPath("$.data.permCodes").isArray());
        }

        @Test
        @DisplayName("查询不存在的角色，返回 1004 错误码")
        void getRole_notFound() throws Exception {
            mockMvc.perform(get("/api/v1/roles/99999")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(1004));
        }
    }

    // ===================== 创建角色 =====================

    @Nested
    @DisplayName("POST /api/v1/roles — 创建角色")
    class CreateRoleTests {

        @Test
        @DisplayName("admin 创建角色成功，返回新角色 ID")
        void admin_createRole_success() throws Exception {
            RoleCreateRequest req = new RoleCreateRequest();
            req.setRoleName("运营人员");
            req.setRoleCode("ROLE_OPERATOR");
            req.setDescription("负责运营工作");

            mockMvc.perform(post("/api/v1/roles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isNumber());
        }

        @Test
        @DisplayName("zhangsan 无权限，创建角色返回 403")
        void zhangsan_createRole_forbidden() throws Exception {
            RoleCreateRequest req = new RoleCreateRequest();
            req.setRoleName("测试角色");
            req.setRoleCode("ROLE_TEST");

            mockMvc.perform(post("/api/v1/roles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + zhangsanToken))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("参数校验：roleCode 不符合 ROLE_ 规范，返回 400")
        void createRole_invalidRoleCode() throws Exception {
            RoleCreateRequest req = new RoleCreateRequest();
            req.setRoleName("测试角色");
            req.setRoleCode("INVALID_CODE"); // 必须以 ROLE_ 开头

            mockMvc.perform(post("/api/v1/roles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isBadRequest()); // GlobalExceptionHandler returns HTTP 400 directly
        }
    }

    // ===================== 权限分配 =====================

    @Nested
    @DisplayName("PUT /api/v1/roles/{id}/permissions — 权限分配")
    class AssignPermissionsTests {

        @Test
        @DisplayName("admin 为角色 2（ROLE_USER）分配权限，返回 200")
        void admin_assignPermissions_success() throws Exception {
            // 给 zhangsan（ROLE_USER）分配 user:list + user:create 权限
            List<Long> permissionIds = List.of(1L, 2L);

            mockMvc.perform(put("/api/v1/roles/2/permissions")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(permissionIds))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("为不存在的角色分配权限，返回 1004 错误码")
        void assignPermissions_roleNotFound() throws Exception {
            List<Long> permissionIds = List.of(1L);

            mockMvc.perform(put("/api/v1/roles/99999/permissions")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(permissionIds))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(1004));
        }

        @Test
        @DisplayName("传入空列表，清空角色所有权限，返回 200")
        void assignPermissions_clearAll() throws Exception {
            List<Long> emptyIds = List.of();

            mockMvc.perform(put("/api/v1/roles/2/permissions")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(emptyIds))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }
    }

    // ===================== 辅助方法 =====================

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

        return objectMapper.readTree(response)
                .path("data")
                .path("accessToken")
                .asText();
    }
}
