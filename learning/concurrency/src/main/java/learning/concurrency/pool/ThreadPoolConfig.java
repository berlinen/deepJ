package learning.concurrency.pool;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

/**
 * 手动配置线程池（阶段三 · 模块三），不使用 {@link java.util.concurrent.Executors} 便捷工厂。
 */
public final class ThreadPoolConfig {

    private static final Logger LOG = Logger.getLogger(ThreadPoolConfig.class.getName());

    private ThreadPoolConfig() {
        throw new AssertionError("No instances.");
    }

    /**
     * 业务线程池（偏 IO 密集型参数示例：队列有界 + 自定义命名 + 拒绝记录日志）。
     *
     * @return {@link ThreadPoolExecutor}
     */
    public static ThreadPoolExecutor businessPool() {
        int core = Math.max(4, Runtime.getRuntime().availableProcessors());
        int max = core * 4;
        return new ThreadPoolExecutor(
                core,
                max,
                60L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(512),
                namedThreadFactory("rbac-biz"),
                loggingAbortHandler());
    }

    /**
     * 定时任务线程池（清理 token、同步权限等）。
     *
     * @return {@link ScheduledThreadPoolExecutor}
     */
    public static ScheduledThreadPoolExecutor scheduledPool() {
        ScheduledThreadPoolExecutor pool =
                new ScheduledThreadPoolExecutor(2, namedThreadFactory("rbac-scheduled"));
                //当你调用 future.cancel() 取消任务时
                //true = 直接把任务从队列里删掉
                // false = 保留在队列，只是标记取消
        pool.setRemoveOnCancelPolicy(true);
        return pool;
    }

    private static ThreadFactory namedThreadFactory(String prefix) {
        AtomicInteger seq = new AtomicInteger(1);
        return r -> {
            Thread t = new Thread(r, prefix + "-" + seq.getAndIncrement());
            t.setDaemon(false);
            return t;
        };
    }

    private static RejectedExecutionHandler loggingAbortHandler() {
        return (r, executor) -> {
            LOG.warning(
                    "task rejected, poolSize="
                            + executor.getPoolSize()
                            + ", active="
                            + executor.getActiveCount()
                            + ", queueSize="
                            + executor.getQueue().size());
            new ThreadPoolExecutor.AbortPolicy().rejectedExecution(r, executor);
        };
    }
}
