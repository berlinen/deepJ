package learning.spring.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分页响应体 — 统一包装分页查询结果
 *
 * <h3>学习要点</h3>
 *
 * <p><b>为什么需要独立的 PageResult 而不直接返回 IPage？</b><br>
 * IPage 是 MyBatis-Plus 内部类型，返回给前端会暴露 MP 框架内部字段（如 records、pages）。<br>
 * 自定义 PageResult 有统一命名规范，隔离框架细节，前端解析更简单。<br>
 * 如果以后换 ORM（如 JPA），前端不用改。</p>
 *
 * <p><b>字段含义</b><br>
 * - list：当前页数据列表（VO 对象）<br>
 * - total：总记录数（用于前端计算总页数）<br>
 * - page：当前页码（从 1 开始）<br>
 * - size：每页大小</p>
 *
 * <p><b>面试题：分页查询时为何要先查 count 再查 list？</b><br>
 * count 返回总记录数，list 只返回当前页数据。<br>
 * MyBatis-Plus 的 selectPage 自动执行两条 SQL（count + select limit）。</p>
 *
 * @param <T> 数据项的类型，通常是 VO（Value Object）
 * @author deepJava 学习练习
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
     * 静态工厂方法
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

    /**
     * 计算总页数
     * <p>公式：(total + size - 1) / size，向上取整</p>
     */
    public int getTotalPages() {
        return (int) Math.ceil((double) total / size);
    }
}
