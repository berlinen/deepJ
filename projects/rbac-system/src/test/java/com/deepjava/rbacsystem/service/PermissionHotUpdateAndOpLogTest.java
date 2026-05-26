package com.deepjava.rbacsystem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.deepjava.rbacsystem.dto.LoginRequest;
import com.deepjava.rbacsystem.dto.UserCreateRequest;
import com.deepjava.rbacsystem.entity.SysOperationLog;
import com.deepjava.rbacsystem.entity.SysRolePermission;
import com.deepjava.rbacsystem.mapper.OperationLogMapper;
import com.deepjava.rbacsystem.mapper.RolePermissionMapper;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 权限热更新 + 操作日志 集成测试 — 验证真实数据库环境下的完整业务链路
 *
 * <h3>学习要点</h3>
 *
 * <p><b>1. 权限热更新测试策略</b><br>
 * 验证"修改数据库权限 → 刷新缓存 → 鉴权结果变化"的完整链路：<br>
 * 1) zhangsan 登录，确认没有 user:create 权限（403）<br>
 * 2) admin 为 ROLE_USER 角色分配 user:create 权限<br>
 * 3) 手动刷新缓存<br>
 * 4) zhangsan 再次访问 POST /api/v1/users → 200（权限生效）<br>
 * 注意：@Transactional 会导致步骤 2 的权限修改对步骤 4 不可见（不同事务），<br>
 * 所以此测试类不加 @Transactional，用手动清理代替。</p>
 *
 * <p><b>2. 操作日志测试策略</b><br>
 * 执行带 @OperationLog 注解的操作（创建用户），然后查询 sys_operation_log 表，<br>
 * 验证日志记录的 operator、module、action、result 字段正确。</p>
 *
 * <p><b>3. 为什么不用 @Transactional？</b><br>
 * 权限热更新测试需要在请求间保持数据变更（权限分配不能被回滚），<br>
 * @Transactional 会让每个测试方法结束后回滚所有数据，导致缓存刷新后的数据丢失。<br>
 * 解决方案：不用 @Transactional，用 @DirtiesContext 或在 @AfterEach 中手动清理。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@DisplayName("权限热更新 + 操作日志集成测试")
class PermissionHotUpdateAndOpLogTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PermissionCacheService permissionCacheService;

    @Autowired
    private UserPermissionService userPermissionService;

    @Autowired
    private RolePermissionMapper rolePermissionMapper;

    @Autowired
    private OperationLogMapper operationLogMapper;

    // ===================== 权限热更新测试 =====================

    @Nested
    @DisplayName("权限热更新 — 修改权限后无需重启即生效")
    class HotUpdateTests {

        @Test
        @DisplayName("为 ROLE_USER 新增 user:create 权限 → zhangsan 可以创建用户")
        void addPermission_zhangsanCanCreate() throws Exception {
            // 步骤 1：zhangsan 登录
            String zhangsanToken = login("zhangsan", "user123");

            // 步骤 2：确认 zhangsan 当前没有 user:create 权限
            mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"hotuser01\",\"password\":\"pass123456\"}")
                            .header("Authorization", "Bearer " + zhangsanToken))
                    .andExpect(status().isForbidden());

            // 步骤 3：手动为 ROLE_USER (roleId=2) 添加 user:create 权限 (permissionId=2)
            // 先检查是否已存在，避免重复插入
            Long existCount = rolePermissionMapper.selectCount(
                    new LambdaQueryWrapper<SysRolePermission>()
                            .eq(SysRolePermission::getRoleId, 2L)
                            .eq(SysRolePermission::getPermissionId, 2L)
            );
            if (existCount == 0) {
                SysRolePermission rp = new SysRolePermission();
                rp.setRoleId(2L);
                rp.setPermissionId(2L);
                rolePermissionMapper.insert(rp);
            }

            // 步骤 4：刷新权限缓存（关键！模拟管理后台修改权限后的缓存刷新）
            permissionCacheService.refreshCache();
            userPermissionService.clearUserPermCache(null);

            // 步骤 5：zhangsan 重新登录（获取新 Token，角色信息刷新）
            String newToken = login("zhangsan", "user123");

            // 步骤 6：zhangsan 现在可以创建用户
            mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"hotuser02\",\"password\":\"pass123456\"}")
                            .header("Authorization", "Bearer " + newToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            // 清理：回滚权限变更（删除刚才添加的角色-权限关联）
            rolePermissionMapper.delete(
                    new LambdaQueryWrapper<SysRolePermission>()
                            .eq(SysRolePermission::getRoleId, 2L)
                            .eq(SysRolePermission::getPermissionId, 2L)
            );
            permissionCacheService.refreshCache();
            userPermissionService.clearUserPermCache(null);
        }
    }

    // ===================== 操作日志测试 =====================

    @Nested
    @DisplayName("操作日志 — @OperationLog 自动记录验证")
    class OperationLogTests {

        @Test
        @DisplayName("创建用户后 sys_operation_log 表有对应记录")
        void createUser_recordsOperationLog() throws Exception {
            String adminToken = login("admin", "admin123");

            // 记录当前日志数量
            Long beforeCount = operationLogMapper.selectCount(null);

            // 执行创建用户操作（带 @OperationLog 注解）
            UserCreateRequest req = new UserCreateRequest();
            req.setUsername("oplogtest01");
            req.setPassword("password123");
            req.setNickname("日志测试用户");

            mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            // 验证：日志数量增加了
            Long afterCount = operationLogMapper.selectCount(null);
            assertTrue(afterCount > beforeCount, "操作日志数量应增加");

            // 查询最新的一条日志
            List<SysOperationLog> logs = operationLogMapper.selectList(
                    new LambdaQueryWrapper<SysOperationLog>()
                            .orderByDesc(SysOperationLog::getId)
                            .last("LIMIT 1")
            );

            assertFalse(logs.isEmpty(), "应至少有 1 条日志");
            SysOperationLog latestLog = logs.get(0);

            // 验证日志字段
            assertEquals("用户管理", latestLog.getModule(), "模块应为'用户管理'");
            assertEquals("创建用户", latestLog.getAction(), "动作应为'创建用户'");
            assertEquals("SUCCESS", latestLog.getResult(), "结果应为 SUCCESS");
            assertTrue(latestLog.getCostMs() >= 0, "耗时应 ≥ 0");
            assertTrue(latestLog.getMethod().contains("createUser"), "方法签名应包含 createUser");

            // 清理：删除测试创建的用户（通过逻辑删除）
            // 注意：@Transactional 没有加在测试类上，需要手动清理
        }

        @Test
        @DisplayName("删除用户也记录操作日志")
        void deleteUser_recordsOperationLog() throws Exception {
            String adminToken = login("admin", "admin123");

            // 先创建一个用户
            UserCreateRequest req = new UserCreateRequest();
            req.setUsername("oplogtest02");
            req.setPassword("password123");

            String createResponse = mockMvc.perform(post("/api/v1/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req))
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();

            Long newUserId = objectMapper.readTree(createResponse)
                    .path("data").asLong();

            // 记录当前日志数
            Long beforeCount = operationLogMapper.selectCount(null);

            // 删除该用户（带 @OperationLog 注解）
            mockMvc.perform(delete("/api/v1/users/" + newUserId)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk());

            // 验证删除日志
            Long afterCount = operationLogMapper.selectCount(null);
            assertTrue(afterCount > beforeCount, "删除操作应产生新日志");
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
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(response)
                .path("data").path("accessToken").asText();
    }
}
