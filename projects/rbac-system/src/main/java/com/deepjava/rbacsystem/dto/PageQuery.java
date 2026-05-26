package com.deepjava.rbacsystem.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 分页查询参数 — 接收前端分页请求参数
 *
 * <h3>学习要点：统一分页参数封装</h3>
 *
 * <p><b>为什么不直接用 @RequestParam 接收 page/size？</b><br>
 * 随着业务发展，分页参数可能增加排序字段、过滤条件等。<br>
 * 封装成对象，使用 {@code @ModelAttribute} 或多个 {@code @RequestParam} 均可绑定，<br>
 * Controller 签名保持干净，Service 层传递统一对象更清晰。</p>
 *
 * <p><b>分页安全防护</b>：<br>
 * - page 下限 1（防止负数页码）<br>
 * - size 上限 100（防止一次拉取过多数据导致 OOM 或数据库压力）<br>
 * 企业实践：通常还会在 Service 层二次校验，防止 size 过大。</p>
 *
 * <p><b>MyBatis-Plus 分页用法</b>：
 * <pre>{@code
 * Page<SysUser> page = new Page<>(query.getPage(), query.getSize());
 * IPage<SysUser> result = userMapper.selectPage(page, wrapper);
 * }</pre>
 * </p>
 *
 * <p><b>面试题：深分页问题如何优化？</b><br>
 * {@code LIMIT 10000, 20} 需要扫描 10020 行，性能差。<br>
 * 方案：游标分页（记录上一页最大 ID，下一页用 {@code WHERE id > lastId LIMIT 20}），
 * 时间复杂度从 O(N) 降为 O(1)，适合瀑布流场景。</p>
 */
@Data
public class PageQuery {

    /**
     * 页码（从 1 开始）
     */
    @Min(value = 1, message = "页码最小为 1")
    private int page = 1;

    /**
     * 每页大小（1-100）
     */
    @Min(value = 1, message = "每页至少 1 条")
    @Max(value = 100, message = "每页最多 100 条")
    private int size = 20;

    /**
     * 关键词搜索（可选）：模糊匹配 username/nickname/email
     */
    private String keyword;
}
