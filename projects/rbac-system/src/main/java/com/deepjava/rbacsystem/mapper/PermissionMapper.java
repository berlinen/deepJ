package com.deepjava.rbacsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.deepjava.rbacsystem.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;

/**
 * 权限 Mapper — 权限表的单表 CRUD 操作入口
 *
 * <h3>学习要点</h3>
 * <p><b>1. BaseMapper 继承即获得全套 CRUD</b><br>
 * 继承 {@code BaseMapper<SysPermission>} 后，MP 自动提供：<br>
 * - insert(entity) / deleteById(id) / updateById(entity)<br>
 * - selectById(id) / selectList(wrapper) / selectPage(page, wrapper)<br>
 * 零 SQL，无需写 XML 或注解，MP 根据实体类元数据生成 SQL。</p>
 *
 * <p><b>2. 为什么权限表不需要自定义 SQL？</b><br>
 * 权限表的查询都是单表操作（按 permCode 查、按 resourceUrl 查），<br>
 * 用 {@code LambdaQueryWrapper} 就够。复杂的多表关联查询（如"用户拥有的权限"）<br>
 * 放在 UserMapper 中，因为那是用户视角的查询。</p>
 *
 * <p><b>3. @Mapper 注解 vs @MapperScan</b><br>
 * 本项目在 {@code MybatisPlusConfig} 中用了 {@code @MapperScan("com.deepjava.rbacsystem.mapper")}，<br>
 * 会自动扫描该包下所有 Mapper 接口。这里再加 {@code @Mapper} 注解是冗余的，<br>
 * 但两种方式等价，企业项目中通常只用 @MapperScan 全局扫描，不必逐个标注。</p>
 */
@Mapper
public interface PermissionMapper extends BaseMapper<SysPermission> {
}
