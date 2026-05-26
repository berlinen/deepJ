package com.deepjava.rbacsystem.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户视图对象（View Object）— 对外返回的用户数据
 *
 * <h3>学习要点：VO vs Entity vs DTO</h3>
 *
 * <p><b>Entity（实体）</b>：与数据库表一一对应，不对外暴露。<br>
 * {@link com.deepjava.rbacsystem.entity.SysUser} 包含 password 字段，
 * 绝对不能返回给前端！</p>
 *
 * <p><b>DTO（Data Transfer Object）</b>：用于接收前端请求数据，
 * 如 {@link UserCreateRequest}，包含校验注解（@NotBlank 等）。</p>
 *
 * <p><b>VO（Value Object）</b>：用于返回给前端，只暴露需要的字段，
 * 隐藏密码、内部状态码等敏感信息，通常比 Entity 字段少。</p>
 *
 * <p><b>分层好处</b>：
 * <ul>
 *   <li>数据库表结构变化不影响 API 契约（Entity 改了，VO 不用改）</li>
 *   <li>避免误返回敏感字段（密码、内部标记等）</li>
 *   <li>VO 可组合多个 Entity 的字段（如用户 + 角色名）</li>
 * </ul>
 * </p>
 *
 * <p><b>面试题：Jackson 序列化时 @JsonIgnore 和 VO 分层哪个更好？</b><br>
 * VO 分层更优。@JsonIgnore 只是"隐藏"字段，字段依然存在于对象中，
 * 一旦代码写错（如返回 Entity 而非 VO）仍有泄露风险。VO 从架构上杜绝泄露。</p>
 */
@Data
public class UserVO {

    private Long id;

    private String username;

    private String nickname;

    private String email;

    private String phone;

    /** 1=启用 0=禁用 */
    private Integer status;

    /** 用户拥有的角色编码列表，如 ["ROLE_ADMIN"] */
    private List<String> roles;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
