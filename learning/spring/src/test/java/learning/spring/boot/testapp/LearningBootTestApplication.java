package learning.spring.boot.testapp;

import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 仅用于自动配置集成测试的空白 Boot 应用（不扫描业务包，避免误拉 {@link learning.spring.demo.DemoApplication} 等）。
 */
@SpringBootApplication(scanBasePackages = "learning.spring.boot.testapp")
public class LearningBootTestApplication {}
