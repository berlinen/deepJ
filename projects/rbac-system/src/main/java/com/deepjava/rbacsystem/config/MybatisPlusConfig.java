package com.deepjava.rbacsystem.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置 — 注册插件和 Mapper 扫描
 *
 * <h3>学习要点</h3>
 * <p><b>1. MybatisPlusInterceptor 机制</b><br>
 * MP 的插件基于 MyBatis 的 Interceptor 机制（动态代理），在 SQL 执行前后介入。
 * MybatisPlusInterceptor 是一个“外层拦截器”，内部包含多个 InnerInterceptor，
 * 按注册顺序依次执行。</p>
 *
 * <p><b>2. 插件注册顺序很重要！</b><br>
 * 顺序错误会导致功能异常。常见顺序：
 * <ol>
 *   <li>PaginationInnerInterceptor — 分页插件，改写 SQL 加 LIMIT/OFFSET，必须最先注册</li>
 *   <li>OptimisticLockerInnerInterceptor — 乐观锁插件，改写 UPDATE 加 WHERE version=?</li>
 *   <li>如有防全表更新插件、租户插件等，放在后面</li>
 * </ol>
 * </p>
 *
 * <p><b>3. @MapperScan</b><br>
 * 扫描 Mapper 接口所在的包。没有它，Spring 不会识别 @Mapper 接口。
 * 也可以不写 @MapperScan，而在每个 Mapper 上标注 @Mapper，两者效果等价。</p>
 */
@Configuration
@MapperScan("com.deepjava.rbacsystem.mapper")
public class MybatisPlusConfig {

    /**
     * 注册 MyBatis-Plus 插件链
     * <p>DbType 决定分页 SQL 的方言：H2 用 LIMIT/OFFSET，MySQL 也是但语法细节不同。
     * 开发用 H2，生产切 MYSQL，建议通过 Spring Profile 动态配置。</p>
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 分页插件（DbType.H2 开发环境，生产切 DbType.MYSQL）
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.H2));
        // 乐观锁插件
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        return interceptor;
    }
}
