package com.deepjava.rbacsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.deepjava.rbacsystem.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户-角色关联 Mapper — sys_user_role 表的 CRUD 操作入口
 *
 * <h3>学习要点</h3>
 * <p><b>1. 关联表与 RBAC 链路</b><br>
 * sys_user_role 是 RBAC 链路的第一跳：用户 → 角色。<br>
 * 唯一索引 (user_id, role_id) 保证同一用户不会重复分配同一角色。</p>
 *
 * <p><b>2. 分配角色的完整流程</b><br>
 * 1. 查用户是否存在且未禁用<br>
 * 2. 查角色是否存在<br>
 * 3. insert 新关联行 (userId, roleId)<br>
 * 4. 如果是动态权限系统，还需清除该用户的权限缓存（Redis）<br>
 * 以上步骤必须在同一事务中完成（模块三 Service 层实现）。</p>
 *
 * <p><b>3. 批量分配场景</b><br>
 * 系统初始化或管理员批量分配角色时，可以用 MP 的 {@code saveBatch()} 批量插入。<br>
 * 注意：saveBatch 默认每 1000 条 flush 一次，大量数据时需调 batch size。</p>
 */
@Mapper
public interface UserRoleMapper extends BaseMapper<SysUserRole> {
}
