package com.deepjava.rbacsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.deepjava.rbacsystem.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色 Mapper — 角色表的单表 CRUD 操作入口
 *
 * <h3>学习要点</h3>
 * <p><b>1. RBAC 模型中角色的定位</b><br>
 * 角色是用户和权限之间的桥梁：用户 → 角色 → 权限。<br>
 * 一个用户可拥有多个角色，一个角色可包含多个权限。<br>
 * 角色表本身是简单的单表，增删改查用 BaseMapper 即可。</p>
 *
 * <p><b>2. roleCode 的命名规范</b><br>
 * Spring Security 的 {@code hasRole('ADMIN')} 内部会自动加 {@code ROLE_} 前缀，<br>
 * 所以数据库存 {@code ROLE_ADMIN}，代码中写 {@code hasRole('ADMIN')} 即可匹配。<br>
 * 如果用 {@code hasAuthority('ROLE_ADMIN')} 则需要写全名，authority 不自动加前缀。</p>
 *
 * <p><b>3. 后续扩展</b><br>
 * 当需要"查询某角色下所有权限"时，不在这里写 SQL，<br>
 * 而是在 RolePermissionMapper 或 Service 层组合查询。</p>
 */
@Mapper
public interface RoleMapper extends BaseMapper<SysRole> {

    /**
     * 查询角色拥有的权限编码列表
     * <p>关联路径：sys_role → sys_role_permission → sys_permission<br>
     * 用于 RoleVO 填充 permCodes 字段，以及角色详情页展示。</p>
     *
     * @param roleId 角色 ID
     * @return 权限编码列表，如 ["user:list", "user:create"]
     */
    @Select("""
            SELECT p.perm_code FROM sys_permission p
            INNER JOIN sys_role_permission rp ON rp.permission_id = p.id
            WHERE rp.role_id = #{roleId} AND p.is_deleted = 0
            """)
    List<String> selectPermCodesByRoleId(@Param("roleId") Long roleId);
}
