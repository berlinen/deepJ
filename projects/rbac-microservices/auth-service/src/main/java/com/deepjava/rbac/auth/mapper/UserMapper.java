package com.deepjava.rbac.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.deepjava.rbac.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户 Mapper — auth-service 只需要查用户和角色
 */
@Mapper
public interface UserMapper extends BaseMapper<SysUser> {

    /** 查询用户的角色编码列表 */
    @Select("SELECT r.role_code FROM sys_role r " +
            "INNER JOIN sys_user_role ur ON r.id = ur.role_id " +
            "WHERE ur.user_id = #{userId} AND r.is_deleted = 0")
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);
}
