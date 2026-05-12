package learning.spring.aop.tx;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 演示「运行时异常被 catch 吞掉」时事务按正常路径提交（未触发回滚）。
 */
@Service
public class SwallowedRuntimeLessonService {

    private final JdbcTemplate jdbc;

    /**
     * @param jdbc JDBC 模板
     */
    public SwallowedRuntimeLessonService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 插入一行后吞掉 {@link RuntimeException}，事务边界仍认为方法成功结束 → 提交。
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertThenSwallowRuntime() {
        jdbc.update("INSERT INTO demo_message (msg) VALUES (?)", "swallowed-row");
        try {
            throw new IllegalStateException("ignored");
        } catch (IllegalStateException ignored) {
            // TARGET 场景 3：异常被 catch 吞掉，事务不会回滚
        }
    }
}
