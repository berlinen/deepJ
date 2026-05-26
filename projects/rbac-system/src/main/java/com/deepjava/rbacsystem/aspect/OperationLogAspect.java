package com.deepjava.rbacsystem.aspect;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.deepjava.rbacsystem.entity.SysOperationLog;
import com.deepjava.rbacsystem.mapper.OperationLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 操作日志切面 — 自动记录标注了 {@link OperationLog} 的方法的操作日志
 *
 * <h3>学习要点：Spring AOP 核心概念</h3>
 *
 * <p><b>AOP 核心术语</b>：
 * <ul>
 *   <li><b>Aspect（切面）</b>：本类。封装横切关注点（操作日志）的模块。</li>
 *   <li><b>JoinPoint（连接点）</b>：程序执行的某个点，如方法调用、异常抛出等。</li>
 *   <li><b>Pointcut（切入点）</b>：切面拦截哪些连接点的规则。<br>
 *     本类用注解切入：{@code @annotation(operationLog)}，即"所有标注了 @OperationLog 的方法"。</li>
 *   <li><b>Advice（通知）</b>：切面在切入点执行的代码。<br>
 *     {@code @Before}（方法前）、{@code @After}（方法后）、{@code @Around}（环绕，最强大）。</li>
 *   <li><b>Weaving（织入）</b>：将切面应用到目标对象的过程。Spring AOP 用动态代理（JDK 或 CGLIB）织入。</li>
 * </ul>
 * </p>
 *
 * <p><b>为什么用 @Around 而不是 @AfterReturning + @AfterThrowing？</b><br>
 * {@code @Around} 可以在方法执行前后都做处理，并能捕获返回值和异常，<br>
 * 适合需要"计时 + 记录结果 + 处理异常"的场景。<br>
 * {@code @AfterReturning} 只在正常返回时执行；{@code @AfterThrowing} 只在异常时执行。<br>
 * 需要同时处理成功和失败两种情况，用 {@code @Around} 最简洁。</p>
 *
 * <p><b>日志不影响主流程的设计</b>：<br>
 * {@code saveLog} 方法用 try-catch 包裹，即使日志写入 DB 失败（如 DB 挂了），
 * 主业务也不会受影响（异常被吞掉，记录到系统日志）。<br>
 * 企业进阶实践：日志写入改为异步（@Async + 线程池），彻底不阻塞主流程。</p>
 *
 * <p><b>参数序列化注意事项</b>：<br>
 * 请求参数用 Jackson 序列化为 JSON 存储，但要注意：
 * <ul>
 *   <li>密码字段需要脱敏（password → "***"）</li>
 *   <li>文件上传、流对象不能直接序列化</li>
 *   <li>参数过大时应截断（TEXT 字段有长度限制）</li>
 * </ul>
 * 当前实现简化处理，生产需要根据实际字段做脱敏。</p>
 *
 * <p><b>面试题：Spring AOP 的两种代理方式是什么？</b><br>
 * 1. JDK 动态代理：目标类实现了接口，Spring 为接口创建代理（反射 + InvocationHandler）<br>
 * 2. CGLIB 代理：目标类无接口，Spring 通过继承目标类创建子类代理<br>
 * Spring Boot 默认对所有 Bean 使用 CGLIB 代理（{@code spring.aop.proxy-target-class=true}）</p>
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private final OperationLogMapper operationLogMapper;
    private final ObjectMapper objectMapper;

    /**
     * 环绕通知：拦截所有标注了 @OperationLog 的方法
     *
     * <p>切入点表达式 {@code @annotation(operationLog)} 的含义：<br>
     * 拦截所有带有 {@code @OperationLog} 注解的方法，<br>
     * 并将注解实例绑定到参数 {@code operationLog}，方便在通知中读取注解属性。</p>
     *
     * @param pjp          连接点（可执行目标方法，获取方法签名、参数等）
     * @param operationLog 目标方法上的 @OperationLog 注解实例
     * @return 目标方法的返回值
     * @throws Throwable 透传目标方法的异常（日志切面不吞业务异常）
     */
    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint pjp, OperationLog operationLog) throws Throwable {
        long startTime = System.currentTimeMillis();
        Object result = null;
        Throwable error = null;

        try {
            // 执行目标方法（必须 return 原始返回值，否则 Controller 收到 null）
            result = pjp.proceed();
            return result;
        } catch (Throwable t) {
            error = t;
            throw t; // 重新抛出：日志切面不应吞掉业务异常
        } finally {
            // finally 块：无论成功还是异常，都记录日志
            long costMs = System.currentTimeMillis() - startTime;
            saveLog(pjp, operationLog, error, costMs);
        }
    }

    /**
     * 将操作记录写入数据库
     *
     * <p>此方法用 try-catch 完整包裹，保证日志写入失败不影响主流程。</p>
     */
    private void saveLog(ProceedingJoinPoint pjp, OperationLog annotation,
                         Throwable error, long costMs) {
        try {
            // 从 SecurityContext 获取当前操作人（JWT 已经将用户信息写入 SecurityContext）
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String operator = (auth != null && auth.isAuthenticated()) ? auth.getName() : "anonymous";

            SysOperationLog opLog = new SysOperationLog();
            opLog.setOperator(operator);
            opLog.setModule(annotation.module());
            opLog.setAction(annotation.action());
            // 方法签名，如 UserController.createUser(..)
            opLog.setMethod(pjp.getSignature().toShortString());
            // 将参数序列化为 JSON（生产环境需要脱敏密码字段）
            opLog.setParams(serializeArgs(pjp.getArgs()));
            // 记录操作结果
            opLog.setResult(error == null ? "SUCCESS" : "FAIL: " + error.getMessage());
            opLog.setCostMs(costMs);
            opLog.setCreatedAt(LocalDateTime.now());

            operationLogMapper.insert(opLog);
        } catch (Exception e) {
            // 日志写入失败时，只记录系统日志，绝对不能影响主业务流程
            log.warn("操作日志写入失败: module={}, action={}, error={}",
                    annotation.module(), annotation.action(), e.getMessage());
        }
    }

    /**
     * 序列化方法参数为 JSON 字符串
     *
     * <p>如果序列化失败（如参数包含不可序列化对象），返回参数数量描述。<br>
     * 生产实践：对 password、token 等敏感字段做脱敏处理再序列化。</p>
     */
    private String serializeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(args);
        } catch (JsonProcessingException e) {
            return "[" + args.length + " args, serialization failed]";
        }
    }
}
