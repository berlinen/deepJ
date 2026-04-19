package learning.concurrency.jmm;

/**
 * 双重检查锁（DCL）单例（阶段三 · 模块一）。
 *
 * <p>为什么需要 {@code volatile}：</p>
 * <ul>
 *   <li>没有 volatile 时，实例构造可能被重排为：分配内存 → 赋值给引用 → 初始化字段。
 *       其他线程可能看到“非空但未完全初始化”的实例。</li>
 *   <li>{@code volatile} 建立 happens-before，禁止该重排，保证可见性与正确发布。</li>
 * </ul>
 */
public final class DclSingleton {

    private static volatile DclSingleton instance;

    private DclSingleton() {}

    /**
     * @return 单例实例
     */
    public static DclSingleton getInstance() {
        if (instance == null) {
            synchronized (DclSingleton.class) {
                if (instance == null) {
                    instance = new DclSingleton();
                }
            }
        }
        return instance;
    }

    /**
     * 测试/重置用（仅用于单测，生产单例不应提供）。
     */
    static void resetForTest() {
        synchronized (DclSingleton.class) {
            instance = null;
        }
    }

    // ====================== 测试 MAIN 方法 ======================
    public static void main(String[] args) {

        // 线程 1 获取单例
        new Thread(() -> {
            DclSingleton instance1 = DclSingleton.getInstance();
            System.out.println("线程1 获取实例：" + instance1);
        }, "线程1").start();

        // 线程 2 获取单例
        new Thread(() -> {
            DclSingleton instance2 = DclSingleton.getInstance();
            System.out.println("线程2 获取实例：" + instance2);
        }, "线程2").start();

        // 线程 3 获取单例
        new Thread(() -> {
            DclSingleton instance3 = DclSingleton.getInstance();
            System.out.println("线程3 获取实例：" + instance3);
        }, "线程3").start();
    }
}
