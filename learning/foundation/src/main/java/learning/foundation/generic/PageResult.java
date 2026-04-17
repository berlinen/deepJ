package learning.foundation.generic;

import java.util.List;
import java.util.Objects;

/**
 * 泛型分页结果（学习用）。
 *
 * <p>设计目标：</p>
 * <ul>
 *   <li>不可变：所有字段 `final`，且 records 做防御性拷贝。</li>
 *   <li>类型安全：由泛型 T 约束记录类型，避免强制转换。</li>
 * </ul>
 *
 * @param <T> 记录类型
 */
public final class PageResult<T> {
    private final List<T> records;
    private final long total;
    private final int page;
    private final int size;

    private PageResult(List<T> records, long total, int page, int size) {
        this.records = List.copyOf(records);
        this.total = total;
        this.page = page;
        this.size = size;
    }

    /**
     * 分页结果工厂方法。
     *
     * @param records 当前页记录（不能为空）
     * @param total 总记录数（必须 >= 0）
     * @param page 当前页（必须 >= 1）
     * @param size 每页大小（必须 > 0）
     * @param <T> 记录类型
     * @return PageResult
     */
    public static <T> PageResult<T> of(List<T> records, long total, int page, int size) {
        Objects.requireNonNull(records, "records must not be null");
        if (total < 0) throw new IllegalArgumentException("total must be >= 0");
        if (page < 1) throw new IllegalArgumentException("page must be >= 1");
        if (size < 1) throw new IllegalArgumentException("size must be >= 1");
        return new PageResult<>(records, total, page, size);
    }

    /**
     * @return 当前页记录（只读视图）
     */
    public List<T> getRecords() {
        return records;
    }

    /**
     * @return 总记录数
     */
    public long getTotal() {
        return total;
    }

    /**
     * @return 当前页（从 1 开始）
     */
    public int getPage() {
        return page;
    }

    /**
     * @return 每页大小
     */
    public int getSize() {
        return size;
    }
}

