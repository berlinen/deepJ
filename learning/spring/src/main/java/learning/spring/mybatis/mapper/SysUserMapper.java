package learning.spring.mybatis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import learning.spring.mybatis.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 系统用户 Mapper，继承 BaseMapper 获得通用 CRUD。
 * <p>
 * 简单查询用 {@code LambdaQueryWrapper}；
 * 复杂多表关联用 XML 或 {@code @Select} 手写 SQL。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 绕过逻辑删除过滤，直接查询原始行（仅测试/运维场景使用）。
     */
    @Select("SELECT * FROM sys_user WHERE id = #{id}")
    SysUser selectRawById(@Param("id") Long id);

    /**
     * 绕过逻辑删除，直接查看 is_deleted 列（用于测试断言）。
     */
    @Select("SELECT is_deleted FROM sys_user WHERE id = #{id}")
    Integer selectDeletedFlag(@Param("id") Long id);

    /**
     * 直接更新版本号（绕过 MP 拦截器，用于测试乐观锁场景）。
     */
    @Update("UPDATE sys_user SET version = #{version} WHERE id = #{id}")
    int updateVersionDirectly(@Param("id") Long id, @Param("version") int version);
}
