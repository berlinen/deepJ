package learning.concurrency.jmm;

import java.util.concurrent.TimeUnit;

/**
 * 可见性演示（阶段三 · 模块一）。
 *
 * <p>
 * 不加 {@code volatile} 时，子线程可能永远看不到主线程对 {@code flag} 的修改（可见性问题）。
 * </p>
 * <p>
 * 加 {@code volatile} 后，写操作对其他线程可见。
 * </p>
 */
public final class VolatileDemo {

    private volatile boolean ready;

    /**
     * 主线程侧：标记就绪。
     */
    public void signalReady() {
        ready = true;
    }

    /**
     * 是否已就绪（供读取线程轮询）。
     *
     * @return 是否就绪
     */
    public boolean isReady() {
        return ready;
    }

    /**
     * 演示：在短超时内轮询 {@link #isReady()}，用于单测（避免无限循环）。
     *
     * @param timeout 超时时间
     * @param unit    时间单位
     * @return 是否在超时前变为 true
     * @throws InterruptedException 中断
     */
    public boolean awaitReady(long timeout, TimeUnit unit) throws InterruptedException {
        long deadline = System.nanoTime() + unit.toNanos(timeout);
        while (!ready) {
            if (System.nanoTime() >= deadline) {
                return false;
            }
            Thread.onSpinWait();
        }
        return true;
    }

    // ==================== 我在这里加 main 方法 ====================
    public static void main(String[] args) throws InterruptedException {
        VolatileDemo demo = new VolatileDemo();

        // 子线程
        new Thread(() -> {
            System.out.println("子线程：开始等待 ready 变成 true...");
            try {
                boolean ok = demo.awaitReady(3, TimeUnit.SECONDS);
                if (ok) {
                    System.out.println("子线程：成功看到 ready = true！");
                } else {
                    System.out.println("子线程：超时了，没看到 ready 变化！");
                }
            } catch (InterruptedException e) {
                // 捕获异常
                e.printStackTrace();
            }
        }).start();

        // 主线程 1秒后修改
        Thread.sleep(1000);
        System.out.println("主线程：把 ready 改成 true");
        demo.signalReady();
    }
}
