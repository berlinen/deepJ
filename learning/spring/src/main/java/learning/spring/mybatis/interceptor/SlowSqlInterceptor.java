package learning.spring.mybatis.interceptor;

import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 慢 SQL 监控拦截器。
 * <p>
 * 拦截所有 MyBatis 查询和更新操作，统计执行时间。
 * 超过阈值的 SQL 自动记录告警日志，包含语句、参数、耗时。
 * <p>
 * <b>企业实践</b>：
 * <ul>
 *   <li>生产环境阈值一般设为 500ms ~ 1s</li>
 *   <li>高级方案会接入 Prometheus + Grafana 做 SQL 监控大盘</li>
 *   <li>{@code recentEntries} 用于测试断言，生产可对接 Metrics 系统</li>
 * </ul>
 */
@Slf4j
@Intercepts({
        @Signature(type = Executor.class, method = "query",
                args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class}),
        @Signature(type = Executor.class, method = "update",
                args = {MappedStatement.class, Object.class})
})
public class SlowSqlInterceptor implements Interceptor {

    private final long thresholdMs;
    private final List<SlowSqlEntry> recentEntries = new CopyOnWriteArrayList<>();

    public SlowSqlInterceptor(long thresholdMs) {
        this.thresholdMs = thresholdMs;
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        Instant start = Instant.now();
        try {
            return invocation.proceed();
        } finally {
            long elapsedMs = Duration.between(start, Instant.now()).toMillis();
            if (elapsedMs > thresholdMs) {
                MappedStatement ms = (MappedStatement) invocation.getArgs()[0];
                Object parameter = invocation.getArgs()[1];
                BoundSql boundSql = ms.getBoundSql(parameter);
                recordSlowSql(boundSql.getSql(), parameter, elapsedMs);
            }
        }
    }

    private void recordSlowSql(String sql, Object parameter, long elapsedMs) {
        SlowSqlEntry entry = new SlowSqlEntry(sql, String.valueOf(parameter), elapsedMs);
        recentEntries.add(entry);
        if (recentEntries.size() > 100) {
            recentEntries.removeFirst();
        }
        log.warn("[SlowSQL] {}ms | {} | params={}", elapsedMs, sql, parameter);
    }

    public List<SlowSqlEntry> getRecentEntries() {
        return List.copyOf(recentEntries);
    }

    public void clearEntries() {
        recentEntries.clear();
    }

    /**
     * 慢 SQL 记录：SQL 语句、参数、耗时。
     */
    public record SlowSqlEntry(String sql, String parameter, long elapsedMs) {
    }
}
