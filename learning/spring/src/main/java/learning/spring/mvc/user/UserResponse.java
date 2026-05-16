package learning.spring.mvc.user;

/**
 * 用户响应 DTO。
 *
 * @param id 用户 ID
 * @param username 用户名
 * @param phoneNumber 手机号
 */
public record UserResponse(long id, String username, String phoneNumber) {
}
