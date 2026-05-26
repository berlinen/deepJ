package com.deepjava.rbacsystem.aspect;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解 — 标记需要记录操作日志的 Controller 方法
 *
 * <h3>学习要点：自定义注解 + AOP</h3>
 *
 * <p><b>为什么用注解而不直接在方法里写日志？</b><br>
 * 操作日志是"横切关注点"（Cross-Cutting Concern），与业务逻辑无关。<br>
 * 如果在每个方法里手写日志代码：
 * <ul>
 *   <li>代码重复（DRY 原则违反）</li>
 *   <li>业务代码与日志逻辑耦合，难以维护</li>
 *   <li>日志字段增减时需修改所有方法</li>
 * </ul>
 * 用注解 + AOP，日志逻辑集中在一处（{@link OperationLogAspect}），
 * 业务方法只需标注 {@code @OperationLog}，完全解耦。</p>
 *
 * <p><b>注解元注解解释</b>：
 * <ul>
 *   <li>{@code @Target(ElementType.METHOD)} — 只能标注在方法上</li>
 *   <li>{@code @Retention(RetentionPolicy.RUNTIME)} — 运行时保留，AOP 读取注解元数据必须用此级别</li>
 *   <li>{@code @Documented} — 出现在 Javadoc 文档中</li>
 * </ul>
 * </p>
 *
 * <p><b>使用示例</b>：
 * <pre>{@code
 * @OperationLog(module = "用户管理", action = "创建用户")
 * public Result<Long> createUser(@Valid @RequestBody UserCreateRequest req) { ... }
 * }</pre>
 * </p>
 *
 * <p><b>面试题：@Retention 三种级别的区别？</b><br>
 * - {@code SOURCE}：编译期丢弃（如 @Override，只给编译器用）<br>
 * - {@code CLASS}：保留在 .class 文件，但 JVM 加载时丢弃（默认，如 Lombok）<br>
 * - {@code RUNTIME}：运行时可通过反射读取（AOP、Spring 注解必须用此级别）</p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperationLog {

    /**
     * 业务模块名称，如"用户管理"、"角色管理"
     */
    String module() default "";

    /**
     * 操作动作描述，如"创建用户"、"分配角色"
     */
    String action() default "";
}
