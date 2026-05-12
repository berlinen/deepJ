package learning.spring.log.annotation;

import java.lang.annotation.*;

/**
 * 标记需要记录日志的方法
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface LogRecord{
    /** 操作描述 */
    String value () default "";
}
