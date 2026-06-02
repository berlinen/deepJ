package learning.spring.common;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 统一基础设施演示 Controller
 *
 * <h3>学习要点</h3>
 * <p>每个接口演示一种 common 组件的用法：
 * <ul>
 *   <li>/demo/success — Result.ok() 成功响应</li>
 *   <li>/demo/page — PageResult 分页响应</li>
 *   <li>/demo/biz-error — BusinessException + ErrorCode 业务异常</li>
 *   <li>/demo/validation — @Valid 参数校验异常</li>
 *   <li>/demo/system-error — 兜底 500 异常</li>
 * </ul></p>
 *
 * @author deepJava 学习练习
 */
@RestController
@RequestMapping("/demo")
public class DemoController {

    /**
     * 演示 Result.ok(data) — 成功返回数据
     * <p>返回 JSON：{"code":200, "message":"success", "data":{...}, "timestamp":...}</p>
     */
    @GetMapping("/success")
    public Result<Map<String, Object>> success() {
        Map<String, Object> data = Map.of(
                "id", 1,
                "username", "admin",
                "roles", List.of("ROLE_ADMIN", "ROLE_USER")
        );
        return Result.ok(data);
    }

    /**
     * 演示 Result.ok() — 成功无数据（如删除操作）
     */
    @DeleteMapping("/delete")
    public Result<Void> delete() {
        // 模拟删除操作
        return Result.ok();
    }

    /**
     * 演示 PageResult — 分页查询结果
     * <p>实际项目中数据从数据库查询，这里用模拟数据</p>
     */
    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {

        List<Map<String, Object>> list = List.of(
                Map.of("id", 1, "name", "张三"),
                Map.of("id", 2, "name", "李四"),
                Map.of("id", 3, "name", "王五")
        );

        PageResult<Map<String, Object>> pageResult = PageResult.of(list, 100, page, size);
        return Result.ok(pageResult);
    }

    /**
     * 演示 BusinessException（用 ErrorCode 枚举） — 业务异常
     * <p>抛出后 GlobalExceptionHandler 拦截 → HTTP 200 + code=1001</p>
     */
    @GetMapping("/biz-error")
    public Result<Void> bizError(@RequestParam(defaultValue = "false") boolean useCustom) {
        if (useCustom) {
            // 方式一：自定义 code + message
            throw new BusinessException(1099, "自定义业务错误");
        } else {
            // 方式二：用 ErrorCode 枚举（推荐）
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
    }

    /**
     * 演示 @Valid 参数校验 — 校验失败触发 MethodArgumentNotValidException
     * <p>GlobalExceptionHandler 捕获 → HTTP 400</p>
     */
    @PostMapping("/validation")
    public Result<String> validation(@Valid @RequestBody CreateUserRequest req) {
        return Result.ok("用户创建成功: " + req.getUsername());
    }

    /**
     * 演示兜底异常 — NullPointerException 等系统 Bug
     * <p>GlobalExceptionHandler 捕获 → HTTP 500 + 隐藏堆栈</p>
     */
    @GetMapping("/system-error")
    public Result<Void> systemError() {
        // 故意制造一个 NullPointerException
        String str = null;
        str.length(); // 💥 NPE!
        return Result.ok();
    }

    // ============ 内部 DTO 类（仅用于演示 @Valid 校验） ============

    /**
     * 创建用户请求 DTO
     * <p>@NotBlank 校验：字段不能为空也不能全是空格</p>
     */
    @Data
    public static class CreateUserRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;

        @NotBlank(message = "密码不能为空")
        private String password;
    }
}
