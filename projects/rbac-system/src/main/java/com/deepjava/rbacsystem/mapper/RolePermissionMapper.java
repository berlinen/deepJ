package com.deepjava.rbacsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.deepjava.rbacsystem.entity.SysRolePermission;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色-权限关联 Mapper — sys_role_permission 表的 CRUD 操作入口
 *
 * <h3>学习要点</h3>
 * <p><b>1. 关联表的意义</b><br>
 * RBAC 多对多关系：一个角色可拥有多个权限，一个权限也可分配给多个角色。<br>
 * 关联表 sys_role_permission 就是解耦角色和权限的中间桥梁。<br>
 * 唯一索引 (role_id, permission_id) 保证同一角色不会重复分配同一权限。</p>
 *
 * <p><b>2. 关联表操作模式</b><br>
 * - 分配权限：insert 新行 (roleId, permissionId)<br>
 * - 撤销权限：deleteByCondition 删除对应行<br>
 * - 查角色下的权限：通过 UserMapper 的多表联查实现，不在本 Mapper 中<br>
 * 企业实践中，分配/撤销通常用 Service 层批量操作 + 事务保证一致性。</p>
 *
 * <p><b>3. 为什么关联表不继承 BaseEntity？</b><br>
 * 关联表是纯粹的"关系记录"，没有独立业务语义，不需要审计字段和逻辑删除。<br>
 * 直接删除关联行即表示撤销关系，无需"软删除"标记。</p>
 */
@Mapper
public interface RolePermissionMapper extends BaseMapper<SysRolePermission> {
}
