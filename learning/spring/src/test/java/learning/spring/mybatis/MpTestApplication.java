package learning.spring.mybatis;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;

/**
 * MyBatis-Plus 学习测试应用。
 * <p>
 * 排除 Security 自动配置，避免认证过滤器干扰持久层测试。
 * {@code AuditingMetaObjectHandler} 在无认证上下文时回退为 "system"。
 */
@SpringBootApplication(
        scanBasePackages = "learning.spring.mybatis",
        exclude = SecurityAutoConfiguration.class
)
public class MpTestApplication {
}
