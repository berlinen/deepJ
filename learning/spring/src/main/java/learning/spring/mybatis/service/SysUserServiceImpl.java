package learning.spring.mybatis.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import learning.spring.mybatis.entity.SysUser;
import learning.spring.mybatis.mapper.SysUserMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 系统用户 Service 实现。
 * <p>
 * 继承 {@link ServiceImpl} 获得通用 CRUD 和批量操作。
 * 复杂查询使用 {@link LambdaQueryWrapper} 构造类型安全的条件。
 */
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser>
        implements SysUserService {

    @Override
    public SysUser findByUsername(String username) {
        return getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
    }

    @Override
    public List<SysUser> listActiveUsersPage(int pageNum, int pageSize) {
        Page<SysUser> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getStatus, 1)
                .orderByAsc(SysUser::getId);
        return page(page, wrapper).getRecords();
    }

    @Override
    public int softDelete(Long id) {
        return baseMapper.deleteById(id);
    }

    @Override
    public boolean updateWithOptimisticLock(SysUser user) {
        return updateById(user);
    }
}
