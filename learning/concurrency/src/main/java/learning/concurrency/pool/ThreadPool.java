package learning.concurrency.pool;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

public final class ThreadPool {
    private static final Logger LOG = Logger.getLogger(ThreadPool.class.getName());

    private ThreadPool() {
        throw new AssertionError("");
    }

    public static ThreadPoolExecutor businessPool() {
        int core = Math.max(4, Runtime.getRuntime().availableProcessors());
        int max = core * 4;
        return new ThreadPoolExecutor(
                core,
                max,
                60L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(512),
                namedThreadFactory("rabc-biz"),
                loggingAbortHandler()
        );
    }

    private static ThreadFactory namedThreadFactory(String prefix) {
        AtomicInteger seq = new AtomicInteger(1);
        return r -> {
            Thread t = new Thread(r, prefix + "-" + seq.getAndIncrement());
            t.setDaemon(false);
            return t;
        };
    }

    public static ScheduledThreadPoolExecutor scheduledPool() {
        ScheduledThreadPoolExecutor pool =
                new ScheduledThreadPoolExecutor(2, namedThreadFactory("rbac-scheduled"));
        pool.setRemoveOnCancelPolicy(true);
        return pool;
    }

    private static RejectedExecutionHandler loggingAbortHandler() {
        return (r, executor)  -> {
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
