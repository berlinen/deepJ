package learning.spring.mybatis.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import learning.spring.mybatis.interceptor.SlowSqlInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置类。
 * <p>
 * 注册三类插件：
 * <ol>
 *   <li>{@link PaginationInnerInterceptor}：物理分页，避免全表查询后内存翻页</li>
 *   <li>{@link OptimisticLockerInnerInterceptor}：乐观锁，基于 version 字段防止并发覆盖</li>
 *   <li>{@link SlowSqlInterceptor}：慢 SQL 监控，记录超过阈值的查询</li>
 * </ol>
 * <p>
 * <b>注意</b>：插件注册顺序很重要——分页必须在最前面，否则翻页 SQL 不会被分页插件处理。
 */
@Configuration
@MapperScan("learning.spring.mybatis.mapper")
public class MybatisPlusConfig {

    /** MyBatis-Plus 内置插件（分页 + 乐观锁） */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 分页插件：指定数据库类型，生成对应的物理分页 SQL
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.H2));
        // 乐观锁插件：自动处理 @Version 字段的比对和递增
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        return interceptor;
    }

    /** 慢 SQL 监控拦截器，阈值 500ms */
    @Bean
    public SlowSqlInterceptor slowSqlInterceptor() {
        return new SlowSqlInterceptor(500);
    }
}
