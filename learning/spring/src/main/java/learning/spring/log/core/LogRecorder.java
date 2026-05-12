package learning.spring.log.core;

import learning.spring.log.props.LogRecordProperties;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;

public class LogRecorder {
    private static final Logger log = LoggerFactory.getLogger(LogRecorder.class);

    private final LogRecordProperties properties;

    public LogRecorder(LogRecordProperties properties) {
        this.properties = properties;
    }

    public void record(String desc, String method, Object[] args, Object result, long cost) {
        if (!properties.isEnabled()) {
            return;
        }
        log.info("【操作日志】描述:{} 方法:{} 耗时:{}ms", desc, method, cost);
        if (properties.isPrintArgs()) {
            log.info("入参:{}", args);
        }
        if (properties.isPrintResult()) {
            log.info("返回值:{}", result);
        }
    }

}
