package com.deepjava.rbacsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.deepjava.rbacsystem.entity.SysOperationLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作日志 Mapper — 继承 BaseMapper，只需 insert 能力
 *
 * <p>日志只追加写入，无需复杂查询，BaseMapper 的 insert 方法即满足需求。<br>
 * 如需按操作人/时间范围查询日志，可在此添加 @Select 方法。</p>
 */
@Mapper
public interface OperationLogMapper extends BaseMapper<SysOperationLog> {
}
