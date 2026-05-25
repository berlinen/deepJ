package learning.spring.mybatis.service;

import com.baomidou.mybatisplus.extension.service.IService;
import learning.spring.mybatis.entity.SysUser;

import java.util.List;

/**
 * 系统用户 Service 接口。
 * <p>
 * 继承 {@link IService} 获得批量操作、链式查询等能力。
 * 自定义业务方法在此声明，实现在 {@code SysUserServiceImpl}。
 */
public interface SysUserService extends IService<SysUser> {

    /**
     * 按用户名精确查找。
     */
    SysUser findByUsername(String username);

    /**
     * 分页查询正常状态用户（status=1），按 ID 升序。
     *
     * @param pageNum  页码（从 1 开始）
     * @param pageSize 每页条数
     * @return 当前页用户列表
     */
    List<SysUser> listActiveUsersPage(int pageNum, int pageSize);

    /**
     * 软删除用户（逻辑删除，数据保留）。
     *
     * @return 影响行数
     */
    int softDelete(Long id);

    /**
     * 乐观锁更新：仅当版本号匹配时才更新成功。
     *
     * @return 更新是否成功
     */
    boolean updateWithOptimisticLock(SysUser user);
}
