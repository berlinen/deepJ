package com.deepjava.rbacsystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志实体 — 记录用户的每次关键操作
 *
 * <h3>学习要点：操作日志表设计</h3>
 *
 * <p><b>操作日志 vs 系统日志（Slf4j）的区别</b>：
 * <ul>
 *   <li>系统日志：面向开发者排查问题，写到文件/ELK，格式自由，量大</li>
 *   <li>操作日志：面向业务审计，写到数据库，结构化，可查询"谁在什么时间做了什么"</li>
 * </ul>
 * 企业合规（如金融、政务）通常要求操作日志持久化到数据库，可查询、可导出。</p>
 *
 * <p><b>为什么不继承 BaseEntity？</b><br>
 * 日志表是追加写入的"不可变"记录，不需要 version（乐观锁）和 is_deleted（逻辑删除）。<br>
 * 继承 BaseEntity 会引入多余字段，增加不必要的复杂性。<br>
 * 日志条目一旦写入就不应修改或删除，只能归档（按时间分表/分区）。</p>
 *
 * <p><b>面试题：操作日志量大时如何处理？</b><br>
 * 1. 异步写入：{@code @Async} 或消息队列，避免日志写入影响主流程响应时间<br>
 * 2. 按月分表：log_2026_01、log_2026_02，历史数据归档后删表<br>
 * 3. 定期清理：保留最近 3 个月，历史数据导出到对象存储</p>
 */
@Data
@TableName("sys_operation_log")
public class SysOperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 操作人用户名（从 SecurityContext 获取） */
    private String operator;

    /** 业务模块，如"用户管理" */
    private String module;

    /** 操作动作，如"创建用户" */
    private String action;

    /** 被调用的方法签名，如 UserController.createUser(..) */
    private String method;

    /** 请求参数（JSON 格式，敏感字段脱敏后存储） */
    private String params;

    /** 操作结果：SUCCESS 或 FAIL:错误信息 */
    private String result;

    /** 操作耗时（毫秒） */
    private Long costMs;

    /** 操作时间 */
    private LocalDateTime createdAt;
}
