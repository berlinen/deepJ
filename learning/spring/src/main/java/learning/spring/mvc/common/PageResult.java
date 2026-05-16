package learning.spring.mvc.common;

import java.util.List;

/**
 * 分页响应模型，避免直接把数据库分页对象暴露给外部接口。
 *
 * @param page 当前页，从 1 开始
 * @param size 每页数量
 * @param total 总记录数
 * @param records 当前页数据
 * @param <T> 数据类型
 */
public record PageResult<T>(int page, int size, long total, List<T> records) {
}
