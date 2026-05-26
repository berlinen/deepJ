package com.deepjava.rbacsystem.controller;

import com.deepjava.rbacsystem.common.Result;
import org.springframework.web.bind.annotation.*;

/**
 * 用户管理控制器 — 演示动态 RBAC 鉴权效果
 *
 * <h3>学习要点</h3>
 * <p><b>1. 为什么不需要 @PreAuthorize？</b><br>
 * 模块三之前，权限控制在 SecurityConfig 中硬编码（静态鉴权）。<br>
 * 模块四引入 DynamicAuthorizationManager 后，权限从数据库动态读取，<br>
 * Controller 不需要写任何权限注解，DynamicAuthorizationManager 自动根据 URL 判断。</p>
 *
 * <p><b>2. 如果同时用 @PreAuthorize 和 DynamicAuthorizationManager 会怎样？</b><br>
 * 两者独立生效：DynamicAuthorizationManager 在 Filter 层判断，<br>
 * @PreAuthorize 在 Controller 层 AOP 代理判断。<br>
 * 先过 Filter 层（403），再过 Controller 层（403）。<br>
 * 企业实践：推荐只用一种，避免双重判断导致维护混乱。</p>
 *
 * <p><b>3. RESTful API 设计规范</b><br>
 * - GET /api/v1/users → 查询用户列表<br>
 * - POST /api/v1/users → 创建用户<br>
 * - PUT /api/v1/users/{id} → 更新用户<br>
 * - DELETE /api/v1/users/{id} → 删除用户<br>
 * URL 相同但 HTTP 方法不同，对应不同权限（user:list / user:create / user:update / user:delete）</p>
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    @GetMapping
    public Result<String> listUsers() {
        return Result.ok("用户列表");
    }

    @PostMapping
    public Result<String> createUser() {
        return Result.ok("用户创建成功");
    }

    @PutMapping("/{id}")
    public Result<String> updateUser(@PathVariable Long id) {
        return Result.ok("用户更新成功: " + id);
    }

    @DeleteMapping("/{id}")
    public Result<String> deleteUser(@PathVariable Long id) {
        return Result.ok("用户删除成功: " + id);
    }
}
