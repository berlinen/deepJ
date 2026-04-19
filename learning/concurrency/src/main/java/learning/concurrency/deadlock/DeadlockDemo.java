package learning.concurrency.deadlock;

/**
 * 死锁相关说明与“反面示例”（阶段三 · 模块四）。
 *
 * <p>本地手工验证：运行 {@link #main(String[])} 后，另开终端对进程执行 {@code jstack &lt;pid&gt;}，
 * 观察死锁检测输出。</p>
 */
public final class DeadlockDemo {

    private static final Object LOCK_A = new Object();
    private static final Object LOCK_B = new Object();

    private DeadlockDemo() {
        throw new AssertionError("No instances.");
    }

    /**
     * 启动两个线程，按相反顺序申请两把锁，形成典型死锁。
     *
     * <p>该方法会立即返回；两个线程在后台保持阻塞。请配合 {@link #main(String[])} 或外部保持进程存活以便用
     * {@code jstack} 观察。</p>
     */
    public static void startClassicDeadlockThreads() {
        Thread t1 =
                new Thread(
                        () -> {
                            synchronized (LOCK_A) {
                                sleepBriefly();
                                synchronized (LOCK_B) {
                                    // unreachable under deadlock
                                }
                            }
                        },
                        "deadlock-t1");

        Thread t2 =
                new Thread(
                        () -> {
                            synchronized (LOCK_B) {
                                sleepBriefly();
                                synchronized (LOCK_A) {
                                    // unreachable under deadlock
                                }
                            }
                        },
                        "deadlock-t2");

        t1.start();
        t2.start();
    }

    private static void sleepBriefly() {
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 本地手工入口：阻塞 stdin 以保持 JVM 存活，便于抓取线程栈。
     *
     * @param args 参数
     */
    public static void main(String[] args) throws Exception {
        startClassicDeadlockThreads();
        System.out.println("Deadlock threads started. Press ENTER to exit...");
        System.in.read();
    }
}
