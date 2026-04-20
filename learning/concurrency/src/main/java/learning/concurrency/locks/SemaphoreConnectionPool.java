package learning.concurrency.locks;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * 基于 {@link Semaphore} 的简易连接池（阶段三 · 模块二）。
 *
 * <p>
 * 约定：池内预先创建 {@code maxSize} 个 {@link Connection}；借出时 {@code acquire}
 * 许可并从队列取出；归还时先入队再释放许可，避免“空队列却被唤醒”的竞态。
 * </p>
 */
public final class SemaphoreConnectionPool {

    private final int maxSize;
    private final Semaphore permits;
    private final BlockingQueue<Connection> idle;

    /**
     * @param maxSize 最大连接数（必须 &gt; 0）
     */
    public SemaphoreConnectionPool(int maxSize) {
        if (maxSize < 1) {
            throw new IllegalArgumentException("maxSize must be >= 1");
        }
        this.maxSize = maxSize;
        this.permits = new Semaphore(maxSize); // 许可证 = 最大连接数
        this.idle = new ArrayBlockingQueue<>(maxSize); // 队列容量一样
        for (int i = 0; i < maxSize; i++) {
            idle.offer(new Connection(i + 1));
        }
    }

    /**
     * @return 最大连接数
     */
    public int maxSize() {
        return maxSize;
    }

    /**
     * 阻塞直到获取到连接。
     *
     * @return 连接（非空）
     * @throws InterruptedException 等待被中断
     */
    public Connection acquire() throws InterruptedException {
        permits.acquire(); // 1. 先拿许可证（没证就阻塞等）
        return idle.take(); // 2. 再从队列拿空闲连接
    }

    /**
     * 在超时时间内尝试获取连接。
     *
     * @param timeout 超时时间
     * @param unit    时间单位
     * @return 连接；超时返回 {@link Optional#empty()}
     * @throws InterruptedException 等待被中断
     */
    public Optional<Connection> tryAcquire(long timeout, TimeUnit unit) throws InterruptedException {
        Objects.requireNonNull(unit, "unit must not be null");
        if (!permits.tryAcquire(timeout, unit)) {
            return Optional.empty();
        }
        return Optional.of(idle.take());
    }

    /**
     * 归还连接（必须为本池签发的实例）。
     *
     * @param connection 连接（非空）
     */
    public void release(Connection connection) {
        Objects.requireNonNull(connection, "connection must not be null");
        idle.offer(connection);
        permits.release();
    }

    /**
     * 当前“可用许可数”，等价于<strong>仍可借出</strong>的连接个数（监控用）。
     *
     * @return 与 {@link Semaphore#availablePermits()} 一致
     */
    public int availablePermits() {
        return permits.availablePermits();
    }

    /**
     * 模拟数据库连接（不可变标识）。
     *
     * @param id 连接编号
     */
    public static final class Connection {
        private final int id;

        Connection(int id) {
            this.id = id;
        }

        /**
         * @return 连接编号
         */
        public int id() {
            return id;
        }
    }

    // ==================== MAIN 测试方法 ====================
    public static void main(String[] args) throws InterruptedException {

        // 创建连接池：最多 2 个连接
        SemaphoreConnectionPool pool = new SemaphoreConnectionPool(2);
        System.out.println("连接池初始化完成，最大连接数：" + pool.maxSize());
        System.out.println("可用连接数：" + pool.availablePermits() + "\n");

        // 线程 1：获取连接
        Thread t1 = new Thread(() -> {
            try {
                SemaphoreConnectionPool.Connection conn = pool.acquire();
                System.out.println("线程1 获取到连接：" + conn.id());
                System.out.println("可用连接数：" + pool.availablePermits());

                Thread.sleep(2000); // 模拟使用连接 2 秒

                System.out.println("线程1 归还连接：" + conn.id());
                pool.release(conn);
                System.out.println("可用连接数：" + pool.availablePermits() + "\n");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // 线程 2：获取连接
        Thread t2 = new Thread(() -> {
            try {
                SemaphoreConnectionPool.Connection conn = pool.acquire();
                System.out.println("线程2 获取到连接：" + conn.id());
                System.out.println("可用连接数：" + pool.availablePermits());

                Thread.sleep(2000);

                System.out.println("线程2 归还连接：" + conn.id());
                pool.release(conn);
                System.out.println("可用连接数：" + pool.availablePermits() + "\n");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // 线程 3：获取连接（会等待，因为只有 2 个连接）
        Thread t3 = new Thread(() -> {
            try {
                System.out.println("线程3 等待连接...");
                SemaphoreConnectionPool.Connection conn = pool.acquire();
                System.out.println("线程3 等待后，获取到连接：" + conn.id());

                pool.release(conn);
                System.out.println("线程3 归还连接");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        t1.start();
        t2.start();
        Thread.sleep(500);
        t3.start();

        t1.join();
        t2.join();
        t3.join();

        System.out.println("\n最终可用连接数：" + pool.availablePermits());
    }
}
