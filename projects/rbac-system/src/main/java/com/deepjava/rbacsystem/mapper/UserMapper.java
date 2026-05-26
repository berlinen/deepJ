package com.deepjava.rbacsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.deepjava.rbacsystem.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户 Mapper — 继承 BaseMapper 获得通用 CRUD，自定义复杂查询
 *
 * <h3>学习要点</h3>
 * <p><b>1. BaseMapper 提供了哪些方法？</b><br>
 * insert / deleteById / updateById / selectById / selectList / selectPage 等。
 * 单表操作零 SQL，复杂查询用 @Select 或 XML 补充。</p>
 *
 * <p><b>2. RBAC 多表关联查询</b><br>
 * RBAC 权限模型的核心查询链路：<br>
 * - 用户 → 用户角色关联 → 角色：查用户拥有的角色编码<br>
 * - 用户 → 用户角色关联 → 角色权限关联 → 权限：查用户拥有的权限编码<br>
 * 这两个查询在登录、鉴权时都会用到。</p>
 *
 * <p><b>3. 为什么用 @Select 而不是 XML？</b><br>
 * 简单 SQL 用 @Select 更直观，复杂 SQL（动态条件、多表关联、分页）建议用 XML。<br>
 * Text Block（"""..."""）是 Java 15+ 特性，多行 SQL 可读性更好。</p>
 */
@Mapper
public interface UserMapper extends BaseMapper<SysUser> {

    /**
     * 查询用户拥有的角色编码列表
     * <p>关联路径：sys_user → sys_user_role → sys_role<br>
     * 用于登录时构建 GrantedAuthority 列表，配合 Spring Security 鉴权。</p>
     *
     * @param userId 用户 ID
     * @return 角色编码列表，如 ["ROLE_ADMIN", "ROLE_USER"]
     */
    @Select("""
            SELECT r.role_code FROM sys_role r
            INNER JOIN sys_user_role ur ON ur.role_id = r.id
            WHERE ur.user_id = #{userId} AND r.is_deleted = 0
            """)
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);

    /**
     * 查询用户拥有的权限编码列表
     * <p>关联路径：sys_user → sys_user_role → sys_role_permission → sys_permission<br>
     * 用于动态 RBAC 鉴权：判断用户是否拥有某个 API 所需的权限。</p>
     *
     * @param userId 用户 ID
     * @return 权限编码列表，如 ["user:list", "user:create", "role:manage"]
     */
    @Select("""
            SELECT p.perm_code FROM sys_permission p
            INNER JOIN sys_role_permission rp ON rp.permission_id = p.id
            INNER JOIN sys_user_role ur ON ur.role_id = rp.role_id
            WHERE ur.user_id = #{userId} AND p.is_deleted = 0
            """)
    List<String> selectPermCodesByUserId(@Param("userId") Long userId);
}
