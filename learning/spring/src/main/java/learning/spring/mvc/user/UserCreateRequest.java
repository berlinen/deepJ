package learning.spring.mvc.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 创建用户请求体。
 *
 * @param username 用户名
 * @param phoneNumber 手机号
 */
public record UserCreateRequest(
        @NotBlank(message = "username must not be blank")
        @Size(min = 3, max = 32, message = "username size must be between 3 and 32")
        String username,

        @NotBlank(message = "phoneNumber must not be blank")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "phoneNumber format is invalid")
        String phoneNumber) {
}
