package learning.spring.aop.tx;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 演示事务与线程绑定：子线程中的 JDBC 不在外层 Spring 事务中。
 */
@Service
public class AsyncThreadBoundLessonService {

    private final JdbcTemplate jdbc;

    /**
     * @param jdbc JDBC 模板
     */
    public AsyncThreadBoundLessonService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 主线程在事务内插入一行，线程池线程再插入一行，最后主线程抛错回滚。
     *
     * <p>预期：主线程插入随外层回滚；子线程使用独立连接，插入通常已提交（与连接池/自动提交配置有关，教学上强调「不要假设子线程参与当前事务」）。</p>
     *
     * @param executor 用于执行子任务的执行器
     * @throws InterruptedException 等待子任务时被中断
     */
    @Transactional(rollbackFor = Exception.class)
    public void outerInsertWorkerInsertThenFail(Executor executor) throws InterruptedException {
        jdbc.update("INSERT INTO demo_message (msg) VALUES (?)", "tx-thread");
        CountDownLatch done = new CountDownLatch(1);
        executor.execute(() -> {
            try {
                jdbc.update("INSERT INTO demo_message (msg) VALUES (?)", "worker-thread");
            } finally {
                done.countDown();
            }
        });
        done.await();
        throw new IllegalStateException("outer-boom");
    }
}
