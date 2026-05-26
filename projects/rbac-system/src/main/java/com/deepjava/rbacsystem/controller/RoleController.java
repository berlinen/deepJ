package com.deepjava.rbacsystem.controller;

import com.deepjava.rbacsystem.aspect.OperationLog;
import com.deepjava.rbacsystem.common.PageResult;
import com.deepjava.rbacsystem.common.Result;
import com.deepjava.rbacsystem.dto.PageQuery;
import com.deepjava.rbacsystem.dto.RoleCreateRequest;
import com.deepjava.rbacsystem.dto.RoleVO;
import com.deepjava.rbacsystem.service.RoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 角色管理控制器 — 角色 CRUD + 权限分配
 *
 * <h3>学习要点：RESTful 资源嵌套 URL 设计</h3>
 *
 * <p><b>权限分配接口 URL 设计</b>：<br>
 * {@code PUT /api/v1/roles/{id}/permissions}<br>
 * 语义：更新角色 id 下的权限集合。<br>
 * 遵循 RESTful 原则：permissions 是 role 的子资源，用嵌套路径表达从属关系。</p>
 *
 * <p><b>RESTful 设计最佳实践</b>：
 * <ul>
 *   <li>路径用名词复数：/users、/roles、/permissions</li>
 *   <li>用 HTTP 方法区分操作：GET=查、POST=创建、PUT=全量更新、DELETE=删除</li>
 *   <li>嵌套资源：/roles/{id}/permissions 表示"角色的权限"</li>
 *   <li>版本号：/api/v1/... 便于向后兼容演进</li>
 * </ul>
 * </p>
 *
 * <p><b>面试题：RESTful API 如何做版本管理？</b><br>
 * 方式一：URL 路径版本号（/api/v1/users）— 最直观，本项目采用<br>
 * 方式二：Header 版本号（Accept: application/vnd.api+json;version=1）— 更 RESTful<br>
 * 方式三：参数版本号（?version=1）— 最简单但不推荐（影响缓存）<br>
 * 企业常用 URL 路径版本号，简单清晰。</p>
 */
@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
@Validated
public class RoleController {

    private final RoleService roleService;

    /**
     * 分页查询角色列表（含权限编码）
     */
    @GetMapping
    public Result<PageResult<RoleVO>> listRoles(@Valid PageQuery query) {
        return Result.ok(roleService.listRoles(query));
    }

    /**
     * 查询单个角色详情（含权限编码）
     */
    @GetMapping("/{id}")
    public Result<RoleVO> getRole(@PathVariable Long id) {
        return Result.ok(roleService.getRole(id));
    }

    /**
     * 创建角色
     *
     * <p>roleCode 必须以 ROLE_ 开头，如 ROLE_MANAGER。</p>
     */
    @PostMapping
    @OperationLog(module = "角色管理", action = "创建角色")
    public Result<Long> createRole(@Valid @RequestBody RoleCreateRequest req) {
        return Result.ok(roleService.createRole(req));
    }

    /**
     * 删除角色（逻辑删除 + 级联清理）
     *
     * <p>同时清理角色-权限关联、用户-角色关联，并刷新权限缓存。</p>
     */
    @DeleteMapping("/{id}")
    @OperationLog(module = "角色管理", action = "删除角色")
    public Result<Void> deleteRole(@PathVariable Long id) {
        roleService.deleteRole(id);
        return Result.ok();
    }

    /**
     * 为角色分配权限（覆盖更新）
     *
     * <p>传入权限 ID 列表，替换该角色现有全部权限。<br>
     * 完成后权限缓存立即刷新，动态鉴权即时生效（无需重启）。</p>
     *
     * <p><b>设计取舍</b>：覆盖更新 vs 增量更新<br>
     * - 覆盖更新：先清空再批量插入，逻辑简单，适合管理后台场景<br>
     * - 增量更新：对比差集，只删除被撤销的、只插入新增的，适合高并发场景<br>
     * 当前采用覆盖更新，角色权限分配操作频率低，简单优先。</p>
     */
    @PutMapping("/{id}/permissions")
    @OperationLog(module = "角色管理", action = "分配权限")
    public Result<Void> assignPermissions(@PathVariable Long id,
                                          @RequestBody List<Long> permissionIds) {
        roleService.assignPermissions(id, permissionIds);
        return Result.ok();
    }
}
