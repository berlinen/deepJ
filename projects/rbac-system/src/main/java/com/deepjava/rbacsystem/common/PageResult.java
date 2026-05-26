package com.deepjava.rbacsystem.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分页响应体 — 统一包装分页查询结果
 *
 * <h3>学习要点</h3>
 *
 * <p><b>1. 为什么需要独立的 PageResult 而不直接返回 IPage？</b><br>
 * IPage 是 MyBatis-Plus 内部类型，返回给前端会暴露 MP 框架内部字段，<br>
 * 且前端需要适配 MP 的字段命名（如 {@code records}、{@code pages}）。<br>
 * 自定义 PageResult 有统一的命名规范，隔离框架细节，前端解析更简单。</p>
 *
 * <p><b>2. 字段含义</b><br>
 * - {@code list}：当前页数据列表（VO 对象）<br>
 * - {@code total}：总记录数（用于前端计算总页数）<br>
 * - {@code page}：当前页码（从 1 开始）<br>
 * - {@code size}：每页大小<br>
 * 前端用 {@code total / size} 可算出总页数，用于分页组件渲染。</p>
 *
 * <p><b>3. 典型 JSON 响应</b><br>
 * <pre>{@code
 * {
 *   "code": 200,
 *   "data": {
 *     "list": [...],
 *     "total": 100,
 *     "page": 1,
 *     "size": 20
 *   }
 * }
 * }</pre>
 * </p>
 *
 * <p><b>4. 面试题：分页查询时为何要先查 count 再查 list？</b><br>
 * count 返回符合条件的总记录数，list 只返回当前页数据。<br>
 * MyBatis-Plus 的 {@code selectPage} 自动执行两条 SQL（count + select limit），<br>
 * 对于复杂查询可手动 selectCount + selectList 避免重复 JOIN 开销。</p>
 *
 * @param <T> 数据项的类型，通常是 VO（Value Object）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    /** 当前页数据列表 */
    private List<T> list;

    /** 总记录数 */
    private long total;

    /** 当前页码（从 1 开始） */
    private int page;

    /** 每页大小 */
    private int size;

    /**
     * 静态工厂方法，从 MyBatis-Plus IPage 转换
     *
     * @param list  当前页数据（已转换为 VO）
     * @param total 总记录数
     * @param page  当前页码
     * @param size  每页大小
     * @param <T>   数据项类型
     * @return PageResult 实例
     */
    public static <T> PageResult<T> of(List<T> list, long total, int page, int size) {
        return new PageResult<>(list, total, page, size);
    }
}
