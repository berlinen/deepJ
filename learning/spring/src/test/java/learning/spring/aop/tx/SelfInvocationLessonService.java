package learning.spring.aop.tx;

import org.springframework.aop.framework.AopContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 演示同类自调用导致 {@link Transactional}（尤其 {@link Propagation#REQUIRES_NEW}）不经过代理从而「失效」。
 */
@Service
public class SelfInvocationLessonService {

    private final JdbcTemplate jdbc;
    private SelfInvocationLessonService self;

    /**
     * @param jdbc JDBC 模板
     */
    public SelfInvocationLessonService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 注入代理自身，用于绕过自调用问题（与 {@link AopContext#currentProxy()} 同类修复思路）。
     *
     * @param self 代理后的本服务
     */
    @Autowired
    public void setSelf(@Lazy SelfInvocationLessonService self) {
        this.self = self;
    }

    /**
     * 场景 1a：{@code this.innerRequiresNew()} 不经过代理，内层 {@code REQUIRES_NEW} 不生效；外层回滚后两行都消失。
     */
    @Transactional(rollbackFor = Exception.class)
    public void outerFailAfterDirectSelfCall() {
        jdbc.update("INSERT INTO demo_message (msg) VALUES (?)", "outer-a");
        this.innerRequiresNew();
        throw new IllegalStateException("outer-boom");
    }

    /**
     * 场景 1b：通过注入的代理调用，内层独立事务提交，仅外层插入回滚。
     */
    @Transactional(rollbackFor = Exception.class)
    public void outerFailAfterLazySelfProxyCall() {
        jdbc.update("INSERT INTO demo_message (msg) VALUES (?)", "outer-b");
        self.innerRequiresNew();
        throw new IllegalStateException("outer-boom");
    }

    /**
     * 场景 1c：与 1b 等价，使用 {@link AopContext#currentProxy()}（需 {@code exposeProxy = true}）。
     */
    @Transactional(rollbackFor = Exception.class)
    public void outerFailAfterAopContextProxyCall() {
        jdbc.update("INSERT INTO demo_message (msg) VALUES (?)", "outer-c");
        ((SelfInvocationLessonService) AopContext.currentProxy()).innerRequiresNew();
        throw new IllegalStateException("outer-boom");
    }

    /**
     * 期望在独立物理事务中提交的内层写入。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void innerRequiresNew() {
        jdbc.update("INSERT INTO demo_message (msg) VALUES (?)", "inner-req-new");
    }
}
