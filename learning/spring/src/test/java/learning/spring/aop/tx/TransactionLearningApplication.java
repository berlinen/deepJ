package learning.spring.aop.tx;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

/**
 * 仅用于 {@link TransactionalProxyLessonIntegrationTest} 的最小 Spring Boot 上下文（H2 + JDBC + 事务代理）。
 */
@SpringBootApplication(scanBasePackages = "learning.spring.aop.tx")
@EnableAspectJAutoProxy(exposeProxy = true)
public class TransactionLearningApplication {}
