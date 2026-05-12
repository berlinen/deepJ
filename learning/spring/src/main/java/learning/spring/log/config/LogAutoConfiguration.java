package learning.spring.log.config;

import learning.spring.log.aspect.LogRecordAspect;
import learning.spring.log.core.LogRecorder;
import learning.spring.log.props.LogRecordProperties;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;


@AutoConfiguration
@ConditionalOnClass(LogRecorder.class)
@EnableConfigurationProperties(LogRecordProperties.class)
@ConditionalOnProperty(prefix = "custom.log.record", name = "enabled", matchIfMissing = true)
public class LogAutoConfiguration {

    @Bean
    public LogRecorder logRecorder(learning.spring.log.props.LogRecordProperties properties) {
        return new learning.spring.log.core.LogRecorder(properties);
    }

    @Bean
    public LogRecordAspect logRecordAspect(LogRecorder logRecorder) {
        return new learning.spring.log.aspect.LogRecordAspect(logRecorder);
    }
}
