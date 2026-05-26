package com.deepjava.rbacsystem.controller;

import com.deepjava.rbacsystem.aspect.OperationLog;
import com.deepjava.rbacsystem.common.PageResult;
import com.deepjava.rbacsystem.common.Result;
import com.deepjava.rbacsystem.dto.PageQuery;
import com.deepjava.rbacsystem.dto.UserCreateRequest;
import com.deepjava.rbacsystem.dto.UserUpdateRequest;
import com.deepjava.rbacsystem.dto.UserVO;
import com.deepjava.rbacsystem.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户管理控制器 — 用户 CRUD + 角色分配
 *
 * <h3>学习要点：权限控制方式选择</h3>
 *
 * <p><b>1. 静态权限（SecurityConfig.antMatchers）</b>：<br>
 * 硬编码在配置类里，修改需要重启，不灵活。<br>
 * 适合少量、固定的公开/私有接口区分（如 /auth/**、/actuator/**）。</p>
 *
 * <p><b>2. 动态权限（DynamicAuthorizationManager）— 本项目选择的方式</b>：<br>
 * 权限配置存在数据库，修改权限无需重启。<br>
 * JWT Token 中只存角色编码（ROLE_ADMIN），权限编码（user:list）存在 DB 中动态查询。<br>
 * Controller 无需任何权限注解，由 DynamicAuthorizationManager 统一层拦截判断。</p>
 *
 * <p><b>3. 方法级权限（@PreAuthorize）— 适用场景与限制</b>：<br>
 * 需要在 JWT 中包含权限编码（而非角色）才能与 hasAuthority 配合使用。<br>
 * 将权限编码放入 JWT 会导致 Token 过大且权限变更后旧 Token 仍然使用旧权限（缓存问题）。<br>
 * 本项目采用 动态权限 模式，不将权限编码放入 JWT，所以不使用 @PreAuthorize。</p>
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Validated
public class UserController {

    private final UserService userService;

    /**
     * 分页查询用户列表
     *
     * <p>支持关键词模糊搜索（username/nickname/email），默认第 1 页 20 条。</p>
     */
    @GetMapping
    public Result<PageResult<UserVO>> listUsers(@Valid PageQuery query) {
        return Result.ok(userService.listUsers(query));
    }

    /**
     * 查询单个用户详情
     */
    @GetMapping("/{id}")
    public Result<UserVO> getUser(@PathVariable Long id) {
        return Result.ok(userService.getUser(id));
    }

    /**
     * 创建用户
     *
     * <p>{@code @Valid} 触发 Bean Validation，校验失败时抛出 MethodArgumentNotValidException，
     * 由 GlobalExceptionHandler 统一处理。</p>
     */
    @PostMapping
    @OperationLog(module = "用户管理", action = "创建用户")
    public Result<Long> createUser(@Valid @RequestBody UserCreateRequest req) {
        return Result.ok(userService.createUser(req));
    }

    /**
     * 更新用户信息（局部更新，null 字段不修改）
     */
    @PutMapping("/{id}")
    @OperationLog(module = "用户管理", action = "更新用户")
    public Result<Void> updateUser(@PathVariable Long id,
                                   @Valid @RequestBody UserUpdateRequest req) {
        userService.updateUser(id, req);
        return Result.ok();
    }

    /**
     * 逻辑删除用户
     */
    @DeleteMapping("/{id}")
    @OperationLog(module = "用户管理", action = "删除用户")
    public Result<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return Result.ok();
    }

    /**
     * 为用户分配角色（覆盖更新）
     *
     * <p>传入角色 ID 列表，替换该用户现有全部角色。空列表 = 清空所有角色。</p>
     */
    @PutMapping("/{id}/roles")
    @OperationLog(module = "用户管理", action = "分配角色")
    public Result<Void> assignRoles(@PathVariable Long id,
                                    @RequestBody List<Long> roleIds) {
        userService.assignRoles(id, roleIds);
        return Result.ok();
    }
}
