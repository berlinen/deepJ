package com.deepjava.rbacsystem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.deepjava.rbacsystem.common.BusinessException;
import com.deepjava.rbacsystem.common.ErrorCode;
import com.deepjava.rbacsystem.common.PageResult;
import com.deepjava.rbacsystem.dto.PageQuery;
import com.deepjava.rbacsystem.dto.UserCreateRequest;
import com.deepjava.rbacsystem.dto.UserUpdateRequest;
import com.deepjava.rbacsystem.dto.UserVO;
import com.deepjava.rbacsystem.entity.SysUser;
import com.deepjava.rbacsystem.entity.SysUserRole;
import com.deepjava.rbacsystem.mapper.UserMapper;
import com.deepjava.rbacsystem.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 用户业务服务 — 用户 CRUD + 角色分配
 *
 * <h3>学习要点：Service 层设计原则</h3>
 *
 * <p><b>1. Service 层职责</b>：
 * <ul>
 *   <li>业务规则：用户名唯一性校验、密码加密等</li>
 *   <li>事务边界：多步操作（如创建用户 + 分配角色）必须在同一事务中</li>
 *   <li>数据转换：Entity → VO，隔离数据库模型和 API 模型</li>
 *   <li>缓存失效：修改数据后清除相关缓存</li>
 * </ul>
 * </p>
 *
 * <p><b>2. @Transactional 注解要点</b>：
 * <ul>
 *   <li>默认传播级别：REQUIRED（有事务就加入，没有就新建）</li>
 *   <li>默认只回滚 RuntimeException，受检异常不回滚，需加 rollbackFor = Exception.class</li>
 *   <li>只读事务：{@code @Transactional(readOnly = true)} 告知数据库只做读操作，可优化性能</li>
 *   <li>事务不生效的坑：同类内部方法调用不经过 AOP 代理，事务不生效</li>
 * </ul>
 * </p>
 *
 * <p><b>3. MyBatis-Plus 局部更新（Partial Update）</b>：<br>
 * {@code entity.updateById()} 默认忽略 null 字段，只更新非 null 字段。<br>
 * 实现"字段为 null = 不修改"的局部更新语义，无需写完整 UPDATE 语句。</p>
 *
 * <p><b>4. 角色分配事务设计</b>：<br>
 * assignRoles 先删除旧关联，再批量插入新关联，整个操作在一个事务里。<br>
 * 如果插入失败，删除操作也会回滚，保证数据一致性。</p>
 *
 * <p><b>面试题：@Transactional(readOnly=true) 能提升性能吗？</b><br>
 * 对 MySQL InnoDB：readOnly=true 告知驱动和 Spring 不开启写事务，<br>
 * 某些情况下可跳过 undo log 生成，节省资源。<br>
 * 对读写分离架构：readOnly=true 可路由到从库，提高读吞吐量。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final UserPermissionService userPermissionService;

    /**
     * 分页查询用户列表
     *
     * <p>支持关键词模糊搜索（username/nickname/email），使用 MyBatis-Plus LambdaQueryWrapper
     * 构建动态 WHERE 条件，避免手拼 SQL 的注入风险和可读性差问题。</p>
     *
     * @param query 分页参数
     * @return 分页用户 VO
     */
    @Transactional(readOnly = true)
    public PageResult<UserVO> listUsers(PageQuery query) {
        // 构建分页对象：第 page 页，每页 size 条
        Page<SysUser> pageParam = new Page<>(query.getPage(), query.getSize());

        // 动态条件：有关键词就 OR 模糊搜索，没有关键词就查全部（is_deleted=0 由 MP 逻辑删除自动追加）
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .like(StringUtils.hasText(query.getKeyword()), SysUser::getUsername, query.getKeyword())
                .or(StringUtils.hasText(query.getKeyword()),
                        w -> w.like(SysUser::getNickname, query.getKeyword())
                                .or().like(SysUser::getEmail, query.getKeyword()))
                .orderByDesc(SysUser::getId);

        Page<SysUser> result = userMapper.selectPage(pageParam, wrapper);

        // Entity → VO：转换时查询角色，生产环境可改为批量查询避免 N+1 问题
        List<UserVO> voList = result.getRecords().stream()
                .map(this::toVO)
                .toList();

        return PageResult.of(voList, result.getTotal(), query.getPage(), query.getSize());
    }

    /**
     * 查询单个用户详情
     *
     * @param id 用户 ID
     * @return 用户 VO
     * @throws BusinessException 用户不存在
     */
    @Transactional(readOnly = true)
    public UserVO getUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        return toVO(user);
    }

    /**
     * 创建用户
     *
     * <p>业务规则：用户名唯一性校验（包含逻辑删除用户），密码 BCrypt 加密后存储。</p>
     *
     * @param req 创建请求
     * @return 新用户 ID
     * @throws BusinessException 用户名已存在
     */
    @Transactional(rollbackFor = Exception.class)
    public Long createUser(UserCreateRequest req) {
        // 业务规则：用户名唯一（包含 is_deleted=1 的用户，防止"删除后重建"导致历史数据混乱）
        Long existCount = userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, req.getUsername())
        );
        if (existCount > 0) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }

        SysUser user = new SysUser();
        user.setUsername(req.getUsername());
        // 密码必须 BCrypt 加密存储，明文密码严禁入库
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setNickname(req.getNickname());
        user.setEmail(req.getEmail());
        user.setPhone(req.getPhone());
        user.setStatus(1); // 新建用户默认启用

        userMapper.insert(user);
        log.info("创建用户成功: id={}, username={}", user.getId(), user.getUsername());
        return user.getId();
    }

    /**
     * 更新用户信息（局部更新，null 字段不修改）
     *
     * @param id  用户 ID
     * @param req 更新请求（null 字段不更新）
     * @throws BusinessException 用户不存在
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateUser(Long id, UserUpdateRequest req) {
        SysUser existing = userMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        // 构建更新对象：只设置非 null 字段，updateById 自动忽略 null（MP 默认策略）
        SysUser update = new SysUser();
        update.setId(id);
        update.setNickname(req.getNickname());
        update.setEmail(req.getEmail());
        update.setPhone(req.getPhone());
        update.setStatus(req.getStatus());

        userMapper.updateById(update);
        log.info("更新用户成功: id={}", id);
    }

    /**
     * 逻辑删除用户
     *
     * <p>MyBatis-Plus {@code @TableLogic} 注解使 deleteById 执行
     * {@code UPDATE sys_user SET is_deleted=1 WHERE id=?}，而非真实 DELETE。<br>
     * 逻辑删除后同时清除该用户的权限缓存，防止已删除用户的 Token 继续有效。</p>
     *
     * @param id 用户 ID
     * @throws BusinessException 用户不存在
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        SysUser existing = userMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        userMapper.deleteById(id);
        // 清除该用户的权限缓存，否则已删除用户的 Token 在缓存过期前仍可访问
        userPermissionService.clearUserPermCache(id);
        log.info("逻辑删除用户: id={}", id);
    }

    /**
     * 为用户分配角色（覆盖更新）
     *
     * <p>先删除该用户所有旧角色关联，再批量插入新角色关联。<br>
     * 整个操作在一个事务中，保证原子性（删了旧的，新的插入失败会全部回滚）。<br>
     * 分配后清除该用户的权限缓存，下次请求时重新加载最新权限。</p>
     *
     * @param userId  用户 ID
     * @param roleIds 角色 ID 列表（空列表 = 清空所有角色）
     * @throws BusinessException 用户不存在
     */
    @Transactional(rollbackFor = Exception.class)
    public void assignRoles(Long userId, List<Long> roleIds) {
        SysUser existing = userMapper.selectById(userId);
        if (existing == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        // 删除该用户当前所有角色关联
        userRoleMapper.delete(
                new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getUserId, userId)
        );

        // 批量插入新角色关联
        for (Long roleId : roleIds) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            userRoleMapper.insert(ur);
        }

        // 清除权限缓存：角色变化后权限也随之变化
        userPermissionService.clearUserPermCache(userId);
        log.info("用户角色分配完成: userId={}, roleIds={}", userId, roleIds);
    }

    /**
     * Entity → VO 转换（同时加载角色编码列表）
     *
     * <p><b>N+1 问题说明</b>：这里每个用户都会发一条查角色的 SQL，列表页 20 条 = 21 条 SQL。<br>
     * 生产优化：先批量查出所有用户 ID 的角色，用 Map 聚合后赋值，只需 2 条 SQL。<br>
     * 当前阶段为了代码清晰度，保持简单实现，后续模块会优化。</p>
     */
    private UserVO toVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setStatus(user.getStatus());
        vo.setCreatedAt(user.getCreatedAt());
        vo.setUpdatedAt(user.getUpdatedAt());
        // 加载角色编码（如 ROLE_ADMIN）
        vo.setRoles(userMapper.selectRoleCodesByUserId(user.getId()));
        return vo;
    }
}
