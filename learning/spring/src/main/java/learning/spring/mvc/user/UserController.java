package learning.spring.mvc.user;

import java.util.List;

import jakarta.validation.Valid;

import learning.spring.mvc.common.ApiResult;
import learning.spring.mvc.common.BusinessException;
import learning.spring.mvc.common.PageResult;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 模块四：标准 RESTful API 示例。
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final List<UserResponse> users = List.of(
            new UserResponse(1L, "admin", "13800138000"),
            new UserResponse(2L, "auditor", "13800138001"),
            new UserResponse(3L, "operator", "13800138002"));

    @GetMapping
    public ApiResult<PageResult<UserResponse>> pageUsers(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(size, 1);
        int fromIndex = Math.min((safePage - 1) * safeSize, users.size());
        int toIndex = Math.min(fromIndex + safeSize, users.size());
        PageResult<UserResponse> result =
                new PageResult<>(safePage, safeSize, users.size(), users.subList(fromIndex, toIndex));
        return ApiResult.success(result);
    }

    @GetMapping("/{id}")
    public ApiResult<UserResponse> getUser(@PathVariable("id") long id) {
        return users.stream()
                .filter(user -> user.id() == id)
                .findFirst()
                .map(ApiResult::success)
                .orElseThrow(() -> new BusinessException(404, "user not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResult<UserResponse> createUser(@Valid @RequestBody UserCreateRequest request) {
        UserResponse response = new UserResponse(100L, request.username(), request.phoneNumber());
        return ApiResult.success(response);
    }
}
