package learning.spring.mybatis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统用户实体，对应 {@code sys_user} 表。
 * <p>
 * 继承 {@link BaseEntity} 获得审计字段、乐观锁、逻辑删除能力。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String nickname;

    private String email;

    private String phone;

    /** 账号状态：0=禁用，1=正常 */
    private Integer status;
}
