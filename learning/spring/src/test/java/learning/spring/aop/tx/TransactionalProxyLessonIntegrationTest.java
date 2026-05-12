package learning.spring.aop.tx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

/**
 * 模块二任务 3：{@code @Transactional} 代理失效与修复（集成测试）。
 *
 * <p>覆盖 TARGET 场景：1）同类 {@code this} 自调用导致 {@code REQUIRES_NEW} 不生效，以及 {@code @Lazy} 自注入 /
 * {@link org.springframework.aop.framework.AopContext#currentProxy()} 修复；3）运行时异常被 catch 吞掉导致提交；
 * 4）子线程 JDBC 不在当前 Spring 事务同步中。</p>
 *
 * <p>场景 2（非 public 方法上的事务可见性）与 JDK 代理 / CGLIB 细节相关，此处不重复断言，面试口述即可。</p>
 */
@SpringBootTest(classes = TransactionLearningApplication.class)
@TestPropertySource(
        properties = {
            "spring.main.web-application-type=none",
            "spring.datasource.url=jdbc:h2:mem:txlearning;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
            "spring.datasource.username=sa",
            "spring.datasource.password=",
            "spring.sql.init.mode=always",
            "spring.sql.init.schema-locations=classpath:schema-tx-learning.sql"
        })
class TransactionalProxyLessonIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SelfInvocationLessonService selfInvocationLessonService;

    @Autowired
    private SwallowedRuntimeLessonService swallowedRuntimeLessonService;

    @Autowired
    private AsyncThreadBoundLessonService asyncThreadBoundLessonService;

    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM demo_message");
        executor = Executors.newSingleThreadExecutor();
    }

    @AfterEach
    void tearDown() {
        executor.shutdown();
    }

    @Test
    void selfInvocationIgnoresRequiresNewEverythingRollsBack() {
        assertThrows(IllegalStateException.class, () -> selfInvocationLessonService.outerFailAfterDirectSelfCall());
        assertEquals(0, countAll());
    }

    @Test
    void lazySelfProxyHonorsRequiresNew() {
        assertThrows(IllegalStateException.class, () -> selfInvocationLessonService.outerFailAfterLazySelfProxyCall());
        assertEquals(1, countAll());
        assertEquals(1, countByMsg("inner-req-new"));
        assertEquals(0, countByMsg("outer-b"));
    }

    @Test
    void aopContextCurrentProxyHonorsRequiresNew() {
        assertThrows(IllegalStateException.class, () -> selfInvocationLessonService.outerFailAfterAopContextProxyCall());
        assertEquals(1, countAll());
        assertEquals(1, countByMsg("inner-req-new"));
        assertEquals(0, countByMsg("outer-c"));
    }

    @Test
    void swallowedRuntimeExceptionStillCommits() {
        swallowedRuntimeLessonService.insertThenSwallowRuntime();
        assertEquals(1, countAll());
        assertEquals(1, countByMsg("swallowed-row"));
    }

    @Test
    void workerThreadInsertSurvivesOuterRollback() throws InterruptedException {
        assertThrows(
                IllegalStateException.class,
                () -> asyncThreadBoundLessonService.outerInsertWorkerInsertThenFail(executor));
        assertEquals(0, countByMsg("tx-thread"));
        assertEquals(1, countByMsg("worker-thread"));
    }

    private long countAll() {
        Long c = jdbc.queryForObject("SELECT COUNT(*) FROM demo_message", Long.class);
        return c == null ? 0 : c;
    }

    private long countByMsg(String msg) {
        Long c = jdbc.queryForObject("SELECT COUNT(*) FROM demo_message WHERE msg = ?", Long.class, msg);
        return c == null ? 0 : c;
    }
}
