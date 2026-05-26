package com.deepjava.rbacsystem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.deepjava.rbacsystem.common.BusinessException;
import com.deepjava.rbacsystem.common.ErrorCode;
import com.deepjava.rbacsystem.common.PageResult;
import com.deepjava.rbacsystem.dto.PageQuery;
import com.deepjava.rbacsystem.dto.RoleCreateRequest;
import com.deepjava.rbacsystem.dto.RoleVO;
import com.deepjava.rbacsystem.entity.SysRole;
import com.deepjava.rbacsystem.entity.SysRolePermission;
import com.deepjava.rbacsystem.entity.SysUserRole;
import com.deepjava.rbacsystem.mapper.RoleMapper;
import com.deepjava.rbacsystem.mapper.RolePermissionMapper;
import com.deepjava.rbacsystem.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 角色业务服务 — 角色 CRUD + 权限分配
 *
 * <h3>学习要点：批量操作事务设计</h3>
 *
 * <p><b>权限分配的"先删后插"模式</b>：<br>
 * 分配权限时，最简单可靠的实现是：
 * <ol>
 *   <li>删除该角色的所有旧权限关联</li>
 *   <li>批量插入新权限关联</li>
 * </ol>
 * 整个操作在一个事务中，保证原子性。<br>
 * 此模式逻辑简单清晰，适合管理后台低并发场景。高并发场景需要 diff（对比新旧权限集合，
 * 只删除差集、只插入新增），避免不必要的写操作和锁争用。</p>
 *
 * <p><b>删除角色的级联处理</b>：<br>
 * 删除角色时需同时处理：角色-权限关联、用户-角色关联、权限缓存刷新。<br>
 * 本项目在 Service 层显式清理，不依赖数据库外键级联。</p>
 *
 * <p><b>面试题：为什么不用数据库外键做级联删除？</b><br>
 * 外键级联删除性能差（锁表范围大），且难以在应用层做业务逻辑（如发通知）。<br>
 * 互联网公司通常"逻辑约束在应用层实现，数据库不加外键"，牺牲少量一致性保障换取性能。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleMapper roleMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final UserRoleMapper userRoleMapper;
    private final UserPermissionService userPermissionService;
    private final PermissionCacheService permissionCacheService;

    /**
     * 分页查询角色列表
     *
     * @param query 分页参数
     * @return 分页角色 VO（含权限编码）
     */
    @Transactional(readOnly = true)
    public PageResult<RoleVO> listRoles(PageQuery query) {
        Page<SysRole> pageParam = new Page<>(query.getPage(), query.getSize());
        Page<SysRole> result = roleMapper.selectPage(pageParam,
                new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId));

        List<RoleVO> voList = result.getRecords().stream()
                .map(this::toVO)
                .toList();

        return PageResult.of(voList, result.getTotal(), query.getPage(), query.getSize());
    }

    /**
     * 查询单个角色详情
     *
     * @param id 角色 ID
     * @return 角色 VO（含权限编码）
     * @throws BusinessException 角色不存在
     */
    @Transactional(readOnly = true)
    public RoleVO getRole(Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ErrorCode.ROLE_NOT_FOUND);
        }
        return toVO(role);
    }

    /**
     * 创建角色
     *
     * <p>roleCode 唯一性校验（同名角色编码不允许重复）。</p>
     *
     * @param req 创建请求
     * @return 新角色 ID
     * @throws BusinessException roleCode 已存在
     */
    @Transactional(rollbackFor = Exception.class)
    public Long createRole(RoleCreateRequest req) {
        Long existCount = roleMapper.selectCount(
                new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getRoleCode, req.getRoleCode())
        );
        if (existCount > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "角色编码已存在: " + req.getRoleCode());
        }

        SysRole role = new SysRole();
        role.setRoleName(req.getRoleName());
        role.setRoleCode(req.getRoleCode());
        role.setDescription(req.getDescription());
        roleMapper.insert(role);

        log.info("创建角色成功: id={}, code={}", role.getId(), role.getRoleCode());
        return role.getId();
    }

    /**
     * 删除角色（逻辑删除）
     *
     * <p>级联清理：角色-权限关联 → 用户-角色关联 → 权限缓存刷新。</p>
     *
     * @param id 角色 ID
     * @throws BusinessException 角色不存在
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteRole(Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ErrorCode.ROLE_NOT_FOUND);
        }

        // 1. 逻辑删除角色本身（@TableLogic，实际执行 UPDATE is_deleted=1）
        roleMapper.deleteById(id);

        // 2. 物理删除角色-权限关联（关联表无逻辑删除设计）
        rolePermissionMapper.delete(
                new LambdaQueryWrapper<SysRolePermission>()
                        .eq(SysRolePermission::getRoleId, id)
        );

        // 3. 物理删除用户-角色关联
        userRoleMapper.delete(
                new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getRoleId, id)
        );

        // 4. 清除所有用户权限缓存 + 刷新 URL→权限映射缓存
        // 简单实现：全量清除；生产可只清除持有此角色的用户
        userPermissionService.clearUserPermCache(null);
        permissionCacheService.refreshCache();

        log.info("删除角色: id={}, code={}", id, role.getRoleCode());
    }

    /**
     * 为角色分配权限（覆盖更新：先删后插）
     *
     * <p>完成后刷新权限缓存（URL→权限映射），动态鉴权即时生效，无需重启服务。</p>
     *
     * @param roleId        角色 ID
     * @param permissionIds 权限 ID 列表（空列表 = 清空所有权限）
     * @throws BusinessException 角色不存在
     */
    @Transactional(rollbackFor = Exception.class)
    public void assignPermissions(Long roleId, List<Long> permissionIds) {
        SysRole role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BusinessException(ErrorCode.ROLE_NOT_FOUND);
        }

        // 删除旧权限关联
        rolePermissionMapper.delete(
                new LambdaQueryWrapper<SysRolePermission>()
                        .eq(SysRolePermission::getRoleId, roleId)
        );

        // 批量插入新权限关联
        for (Long permId : permissionIds) {
            SysRolePermission rp = new SysRolePermission();
            rp.setRoleId(roleId);
            rp.setPermissionId(permId);
            rolePermissionMapper.insert(rp);
        }

        // 刷新 URL→权限映射缓存（关键！否则动态鉴权无法感知权限变化）
        permissionCacheService.refreshCache();
        // 清除所有用户权限缓存（下次鉴权时从 DB 重新加载）
        userPermissionService.clearUserPermCache(null);

        log.info("角色权限分配完成: roleId={}, permCount={}", roleId, permissionIds.size());
    }

    /**
     * Entity → VO 转换（同时加载权限编码列表）
     */
    private RoleVO toVO(SysRole role) {
        RoleVO vo = new RoleVO();
        vo.setId(role.getId());
        vo.setRoleName(role.getRoleName());
        vo.setRoleCode(role.getRoleCode());
        vo.setDescription(role.getDescription());
        vo.setCreatedAt(role.getCreatedAt());
        // 加载该角色的权限编码列表
        vo.setPermCodes(roleMapper.selectPermCodesByRoleId(role.getId()));
        return vo;
    }
}
